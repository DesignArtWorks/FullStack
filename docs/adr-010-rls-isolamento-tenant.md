# ADR-010 — Isolamento entre empresas no PostgreSQL com Row Level Security

- Status: aprovada por Wemerson em 28/12/2026, válida a partir da integração em `develop`
- Issue: #181, filha da #99
- Relacionadas: [arquitetura de isolamento](arquitetura-isolamento-multi-tenant.md), [ADR-005](adr-005-secrets-producao-aws.md), [ADR-009](adr-009-revalidacao-jwt-estado-autoritativo.md)

## Contexto

Os services são a primeira barreira entre empresas. A defesa em profundidade precisa valer também para consulta sem `companyId`, SQL nativo e relações entre registros. O banco ainda é de desenvolvimento, o que torna a mudança de esquema e de usuários mais barata agora do que depois da produção.

## Decisão

1. `TenantAccessScope` é a origem única do escopo: `TENANT` pelo principal autenticado, `GLOBAL` para `SYSTEM_ADMIN` ou acesso de sistema explícito, `NONE` nos demais casos.
2. O filtro Hibernate é ativado em cada sessão aberta (`TenantPersistenceConfiguration`).
3. `TenantAwareDataSource` grava `app.tenant_scope` e `app.tenant_id` a cada conexão emprestada do pool. As políticas `tenant_isolation` usam esses valores. Sem escopo, nenhuma linha de empresa é visível.
4. Turnos, trocas, ausências e ciências gravam `company_id` obrigatório. Referências compostas recusam relações entre empresas.
5. O backend executa com um usuário sem posse das tabelas e sem DDL. Somente o Flyway usa o dono. O backend não sobe se o usuário de execução puder ignorar RLS.

## Empresa histórica

A empresa do turno é a do funcionário na criação e não muda. O banco recusa trocar a empresa de um funcionário que já tenha turnos, trocas ou ausências.

## Fluxos que cruzam empresas

| Fluxo | Como obtém acesso |
| --- | --- |
| Login, cadastro, convite e recuperação de senha (`/api/v1/auth/`) | rota declarada em `TenantIsolationFilter` |
| Webhook do Stripe | rota declarada em `TenantIsolationFilter`; a assinatura continua validada |
| Identidade a partir do JWT | `callAsSystem` em `AuthoritativeIdentityService` |
| E-mail único no perfil | `callAsSystem`, devolve somente existência |
| Verificação de demonstração | `DemoAccountGuard` abre escopo de sistema somente para conferir a existência de contas reservadas fora de development exclusivo |
| Dados iniciais | `DataInitializer` abre escopo de sistema antes da transação somente em development exclusivo com opt-in |
| `SYSTEM_ADMIN` | papel validado no backend, como antes |

Não há tarefas agendadas. Uma tarefa futura precisa definir a empresa ou abrir acesso de sistema antes da transação.

## Alternativas

- **Somente o filtro Hibernate:** não cobre SQL nativo nem relações.
- **Uma sessão por requisição (`open-in-view`):** retém conexões e não cobre fluxos fora de HTTP.
- **`SET LOCAL` por transação:** não cobre as consultas feitas fora de transação, que existem hoje.
- **`FORCE ROW LEVEL SECURITY`:** aplicaria RLS também ao dono, atingindo migrações, backup e a verificação das referências. A separação de usuários resolve sem esse efeito.
- **Esquema ou banco por empresa:** custo operacional desproporcional ao estágio do produto.

## Consequências e riscos

- Há uma ida extra ao banco a cada conexão emprestada. Medir antes de definir a capacidade de produção.
- O escopo é uma variável de sessão. PgBouncer em modo transação não é compatível. O RDS Proxy tende a fixar a conexão, reduzindo o ganho dele.
- RLS protege contra consulta incorreta. Não substitui a autorização por recurso nem contém quem consiga executar SQL arbitrário com o usuário do backend.
- `ddl-auto: update` deixa de ser usado em desenvolvimento. O esquema muda somente por Flyway.
- Tabela nova precisa de política RLS ou de registro como global em `TenantRowLevelSecurityIntegrationTest`, que falha se nenhum dos dois existir.

## Atualização de um banco local existente

1. Fazer `pg_dump` do banco.
2. Definir `ESCALA_DB_APP_USER` e `ESCALA_DB_APP_PASSWORD` no `.env` da raiz.
3. Recriar o contêiner sem apagar o volume: `docker compose up -d postgres`.
4. Criar o usuário: `docker compose exec postgres sh /docker-entrypoint-initdb.d/10-init-multiple-databases.sh`.
5. Subir o backend. O Flyway aplica as migrações e concede as permissões.

A migração para sem alterar dados se encontrar empresa ausente ou relação entre empresas, informando apenas totais.

## Reversão

Restaurar o `pg_dump` e voltar a versão anterior do backend. A versão anterior não grava `company_id` em turnos e não funciona com o esquema novo, portanto não há reversão só da aplicação. Para um problema de política em ambiente local, corrigir por nova migração; não desabilitar RLS em ambiente compartilhado.
