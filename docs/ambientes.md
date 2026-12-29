# Documentacao de Ambientes

Data: 2026-06-30

## Ambiente local oficial

O ambiente local oficial roda pelo `docker-compose.yml` na raiz do monorepo.

Antes da primeira subida, copie `.env.compose.example` para `.env` na raiz e substitua todos os placeholders. Os antigos `.env` versionados por componente nao sao fonte de configuracao do Compose.

### Servicos expostos

- Frontend Next.js: `http://localhost:3000`
- Backend Spring Boot: `http://localhost:8080`
- Strapi CMS: `http://localhost:1337`
- PostgreSQL: `localhost:5432`
- Redis: `localhost:6379`

### Topologia interna do Compose

- `frontend` consome o backend por `http://backend:8080`
- `frontend` consome o Strapi internamente por `http://strapi:1337`
- `frontend` consome Redis autenticado internamente no host `redis`, porta `6379` para rate limit e estado efemero de borda
- `backend` consome Redis por `REDIS_HOST`/`REDIS_PORT` para locks curtos e expansao de cache
- `strapi` e `backend` compartilham o `postgres`, mas com bancos/usuarios separados
- Todos os servicos usam a rede `escala-network`

### Ordem de subida e healthchecks

O compose atual usa `healthcheck` e `depends_on.condition: service_healthy` para reduzir corridas de startup:

- `postgres`: `pg_isready`
- `backend`: `GET /actuator/health`
- `strapi`: `GET /admin`
- `frontend`: `GET /api/auth/session`
- `redis` deve responder PONG ao healthcheck autenticado do Compose e recusar PING anônimo.

Isso foi introduzido porque o frontend estava tentando chamar o backend e o Strapi antes de ambos ficarem prontos, gerando `ECONNREFUSED` e erros falsos em SSR/BFF.

## Variaveis locais mais sensiveis

### Frontend

- `API_BASE_URL=http://backend:8080`
- `NEXT_INTERNAL_STRAPI_URL=http://strapi:1337`
- `NEXT_PUBLIC_STRAPI_PUBLIC_URL=http://localhost:1337`
- `NEXTAUTH_URL=http://localhost:3000`
- `NEXTAUTH_SECRET=...`
- `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` quando Google SSO estiver ativo

### Backend

- variaveis sao injetadas pelo Compose a partir do `.env` ignorado na raiz
- `Backend/java-app1/demo/.env.example` documenta execucao isolada do componente
- `application.yml` nao deve mais conter fallback versionado para `JWT_SECRET`, `STRAPI_BASE_URL`, banco ou Redis
- credenciais JWT e integracoes externas ficam fora da imagem
- o backend expoe `GET /actuator/health` para readiness local
- `DB_USER` e o usuario de execucao, sujeito a RLS; `DB_MIGRATION_USER` e o dono das tabelas e serve somente ao Flyway. Atualizacao de banco local existente: [ADR-010](adr-010-rls-isolamento-tenant.md)
- todos os profiles usam `ddl-auto=validate` + Flyway

### Redis

- `REDIS_HOST=redis`
- `REDIS_PORT=6379`
- `REDIS_PASSWORD` obrigatório no Compose de desenvolvimento (#143)
- uso atual:
  - lock distribuido para geracao/publicacao de escala
  - rate limit no BFF do frontend
  - base para evolucao de cache curto e idempotencia

### Strapi

- variaveis sao injetadas pelo Compose a partir do `.env` ignorado na raiz
- `Backend/cms-strapi/.env.example` documenta execucao isolada do componente
- `DATABASE_*` apontando para o `postgres`
- `STRAPI_CRON_ENABLED`, `STRAPI_AUTO_SEED_MARKETING` e `STRAPI_FORCE_MARKETING_SEED` governam bootstrap editorial

## Ambiente de homologacao

Objetivo:

- testes integrados
- smoke tests de deploy
- validacao de auth, BFF, backend, CMS e billing

Diretrizes:

- bases mascaradas ou controladas
- segredos vindos do provedor e nunca commitados
- `JWT_SECRET`, `DB_PASS`, `REDIS_PASSWORD`, `STRAPI_BASE_URL`, Stripe, Google e Recaptcha devem vir de secret manager ou variaveis injetadas pelo ambiente
- Swagger nao deve ficar publico sem restricao fora do ambiente local
- logs e tracing habilitados
- A decisao normativa de armazenamento, IAM, KMS, rotacao e recuperacao esta em [ADR-005](adr-005-secrets-producao-aws.md). Homologacao usa cofre e roles proprios, nunca valores ou referencias de producao.

## Ambiente de producao

Diretrizes minimas:

- TLS fim a fim
- segredos em secret manager
- frontend, backend e Strapi em rede privada quando possivel
- Redis privado com TLS e autenticação obrigatórios. Ver o contrato da #173 abaixo.
- Em producao, portas expostas pelo Compose local nao sao permitidas: a matriz de rotas publicas, servicos internos e administracao esta na [ADR-007](adr-007-exposicao-servicos-producao.md).
- O contrato de autenticacao entre browser, NextAuth/BFF e Spring (cookies, Bearer, CORS, CSRF, logout e ausencia atual de refresh) esta na [ADR-008](adr-008-autenticacao-bff-nextauth-spring.md).
- A revalidacao de usuario, roles e tenant para cada access token esta definida na [ADR-009](adr-009-revalidacao-jwt-estado-autoritativo.md).
- banco com backup automatizado e restore testado
- headers de seguranca no frontend
- observabilidade de aplicacao e infraestrutura
- Secrets Manager e o mecanismo padrao para chaves e credenciais; SSM Parameter Store `SecureString` + KMS fica restrito a configuracoes sensiveis estaveis justificadas. Consulte [ADR-005](adr-005-secrets-producao-aws.md).

### Redis gerenciado da #173 em homologação e produção

O Compose de produção requer um primário externo sem sharding. Não inicia Redis nem publica 6379. Usar DNS privado do primário em `REDIS_HOST`, sem esquema ou caminho. O padrão de `REDIS_PORT` é 6379. Confirmar em homologação que somente os grupos de segurança do Spring e BFF alcançam o endpoint e que o certificado cobre o hostname.

| Cliente | Usuário ACL | Entrada no Compose | Chaves |
|---|---|---|---|
| Spring | spring | `REDIS_SPRING_PASSWORD` | escala:public:*, escala:schedule-cycle:*, escala:schedule-generate:* |
| Next BFF | bff | `REDIS_BFF_PASSWORD` | escala:bff:* |

Injetar valores distintos do cofre do ambiente. Cada processo recebe somente sua senha em `REDIS_PASSWORD`. O manifesto fixa TLS e desabilita fallback em memória. O BFF usa variáveis separadas com `REDIS_URL` vazia. Não imprimir a saída de configuração com segredos reais. Validar com `python3 -B scripts/security/check_compose_exposure.py docker-compose.prod.yml` usando o renderizador sintético da CI.

A antiga senha única não configura este manifesto. Antes da transição, drenar escritores, aguardar expiração de locks e janelas de limite, validar contadores e prontidão e só então liberar tráfego. Não misturar réplicas que usam primários diferentes. Preservar eventuais volumes antigos até revisão. Consultar [recuperação da #173](../specs/173-redis-elasticache/plan.md).

## Subdominios esperados para producao

- `www.*`: site publico e landing pages
- `app.*`: aplicacao principal
- `api.*`: backend Spring Boot
- `cms.*`: painel/editorial do Strapi
- `assets.*`: CDN/arquivos publicos

## Regras operacionais

- O frontend nunca deve apontar para `localhost:8080` quando estiver dentro de container; deve usar o hostname do servico Docker
- O BFF do Next.js deve ser a porta de entrada do browser para fluxos autenticados
- O Strapi permanece como fonte editorial; dados transacionais seguem no backend Java
- O `.env` local do backend pode existir em desenvolvimento, mas o valor real de `JWT_SECRET` deve ser rotacionado e retirado do Git antes de homolog/producao
- Nenhuma aplicacao Strapi deve existir diretamente em `Backend/`; o unico CMS suportado e `Backend/cms-strapi`

## Dados de demonstração do Spring Boot (#188)

O padrão é iniciar sem exemplos. O Flyway mantém o catálogo de papéis e o gatilho de capacidade sem criar contas ou empresas. Para uma base descartável local, use apenas o perfil ativo `development` e defina `APPLICATION_SEED_ENABLED=true` no processo do backend durante a primeira inicialização. Depois desligue a opção. O Compose de produção fixa a opção em falso.

As seis contas só são criadas se a empresa de demonstração ainda não existir. Para entrar com uma delas, injete no processo Java a variável individual `APPLICATION_SEED_PASSWORDS_<ALIAS>` antes da criação. Os aliases são ADMIN, FUNCIONARIO, DIR, GER, COORD e SUP. Use valores únicos com pelo menos oito caracteres e até 72 bytes UTF-8. Não versione, imprima ou compartilhe senhas. Sem valor, o backend gera um valor aleatório individual que não é exibido. Apenas hashes BCrypt são armazenados. Reiniciar não redefine credenciais nem completa uma empresa existente.

O administrador global do Escala usa o papel `SYSTEM_ADMIN`. Seu provisionamento deve ser separado, autorizado e auditado, com identidade própria registrada no banco da aplicação. O seed não concede esse papel. A conta técnica do PostgreSQL possui credenciais independentes e não confere permissões no Escala.

Fora do desenvolvimento exclusivo, `DEMO_ACCOUNT_PRESENT` bloqueia a inicialização se o tenant reservado contiver uma das contas conhecidas. Isole a base, preserve backup e investigue antes de qualquer saneamento. Não altere o perfil para contornar a proteção. O bloqueio não identifica contas renomeadas. Nunca copie bases locais para homologação ou produção.

Em banco vazio com usuário técnico sem permissão de criar extensões, prepare `pgcrypto` antes de iniciar o Flyway. A migração V2026070101 já exige a extensão. No ensaio descartável, o Flyway usa o dono da base de teste. O Spring executa consultas com outro papel, sem privilégios de proprietário e sujeito a RLS.

### Atualização da #188 sobre a #199

A partir da reconciliação do PR #201, bases de develop com V2026122850 e V2026122851 recebem V2026122852 normalmente. A migração atualiza a função usada pelo gatilho adiado da #199. A cobertura é avaliada no commit por empresa, setor, dia e janela ativa. Um turno de outro horário não supre o mínimo da janela de origem.

A versão experimental V2026122801 do Draft foi retirada antes da integração. Para repetir o ensaio, use uma nova base descartável. Se essa versão aparecer no histórico de uma base com dados a preservar, interrompa a atualização e planeje uma migração assistida em cópia isolada. Não apague dados nem use repair para ocultar a divergência.

### Isolamento e dados de demonstração (#181)

A versão V2026122852 de develop pertence à #188. O PR #203 passa a aplicar V2026122854 para os vínculos por empresa e V2026122855 para as políticas. Se a base já recebeu uma versão experimental do #203 com números anteriores, interrompa a atualização e preserve o histórico. Valide uma restauração em cópia isolada antes de prosseguir. Não use repair para ocultar diferenças de checksum.

Siga a [ADR-010](adr-010-rls-isolamento-tenant.md) para separar o dono das tabelas do usuário de execução. O guard da #188 verifica apenas a existência das contas reservadas, mesmo sem login na inicialização. O seed local abre o escopo antes da transação. Ambos encerram esse acesso ao terminar, inclusive em erro. O usuário de execução permanece sujeito a RLS.
