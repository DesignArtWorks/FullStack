# Plano da #188

Base origin/develop 64235ef. Revisar DataInitializer, Flyway, application.yml, manifestos Compose, testes e documentação. Remover DDL do runner e garantir o catálogo de papéis sem atribuições. O gatilho legado declara setor BIGINT, enquanto o schema usa UUID. Manter a verificação em PostgreSQL via migração versionada. Sem endpoints novos nem alteração de autorização.

## Constituição antes das tarefas

| ID | Estado | Evidência ou responsável |
|---|---|---|
| CON-01 | PASS desenho | Spring e Flyway controlam inicialização. |
| CON-02 | PASS desenho | Configuração e persistência fora do domínio. |
| CON-03 | PENDING | Engenharia verifica proteção de empresas existentes. |
| CON-04 | PENDING | Engenharia prova opt-in e idempotência. |
| CON-05 | PENDING | Somente fixtures efêmeras e saídas agregadas. |
| CON-06 | N/A | Nenhum contrato REST ou evento alterado. |
| CON-07 | N/A | Sem mudança de tela. |
| CON-08 | PENDING | RED, GREEN, integração, Docker e gates. |
| CON-09 | PENDING | H2, PR e integração posteriores. |

Rollback por correção progressiva mantendo seed desligado. Não apagar dados ou reverter para inicialização automática. Registrar divergências em cópia isolada.

O gatilho preserva BEFORE UPDATE OR DELETE, a referência NEW para atualização e OLD para exclusão e a exclusão da própria linha da contagem diária. A migração usa os tipos da tabela e restringe capacidade e funcionários à empresa. Regras sobre intervalos sobrepostos e concorrência permanecem fora desta entrega. Falha de migração agora impede inicialização. Conferir propriedade da função legada antes de atualizar bancos existentes.

FR-05 usa DemoAccountGuard na inicialização e uma fixture isolada em scripts/security/seed-profiles.py. Não há mudança em TenantContext ou IAM. O controle reconhece o par de identificadores reservado, sem tentar identificar contas renomeadas. Inventário manual continua necessário antes de promover uma base.

## Revisão local antes de propor PR

| ID | Estado | Evidência |
|---|---|---|
| CON-01 | PASS | Spring mantém IAM e PostgreSQL mantém a estrutura via Flyway. |
| CON-02 | PASS | Alterações de configuração e persistência, sem dependências novas. A migração hexagonal continua gradual. |
| CON-03 | PASS local | Papel global separado da demonstração. Gatilho filtra por empresa. |
| CON-04 | PASS local | Condição exclusiva e transação única para demonstração. |
| CON-05 | PASS local | Dados sintéticos, BCrypt, proteção sem exclusão e sem log dos identificadores. |
| CON-06 | N/A | Sem modificação REST, eventos ou comunicações. |
| CON-07 | N/A | Não há mudança visual ou comercial. |
| CON-08 | Parcial | Evidências locais em tasks.md. CI ainda pendente. |
| CON-09 | Pendente | Revisão H2 pelo responsável, publicação, checks e PR para develop. Sem promoção para main. |
