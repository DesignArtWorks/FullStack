# CI obrigatorio do monorepo

## Objetivo

O workflow `.github/workflows/backend-integration.yml` e o gate tecnico de Pull Requests destinados a `develop` e `main`. Ele tambem executa em pushes para `main` e pode ser disparado manualmente para diagnostico. Pushes em `develop` nao iniciam uma segunda execucao: essa branch so recebe mudancas por Pull Request ja validado, e a promocao para `main` abre outro Pull Request. O caminho historico foi preservado para que o proprio Pull Request de bootstrap execute o workflow ja reconhecido pelo GitHub.

O workflow nao usa filtros por caminho: uma mudanca transversal sempre executa todos os checks obrigatorios. O `GITHUB_TOKEN` possui somente `contents: read`, e nenhuma validacao basica depende de secrets de producao.

A organizacao restringe o GitHub Actions a workflows e actions locais. Por isso o pipeline nao depende de actions externas: usa Git nativo para checkout e imagens oficiais Docker para Maven/Java 25 e Node.js 22. Essa decisao preserva a politica organizacional sem conceder uma excecao ampla a terceiros.

## Checks estaveis

| Check | Comandos e garantias |
| --- | --- |
| `Backend / Unit and Build` | executa `mvn -B package` com a política de transferência abaixo, que compila, executa os testes unitarios e gera o artefato em `maven:3.9-eclipse-temurin-25` |
| `Backend / Integration` | exige `docker info`, executa `./mvnw -B -Dapi.version=1.44 -Pintegration test` em Java 25 com acesso ao Docker/Testcontainers e rejeita relatorios ausentes, vazios ou com testes ignorados |
| `Frontend / Quality and Build` | `pnpm install --frozen-lockfile`, `pnpm run lint`, `pnpm run typecheck` e `pnpm run build` |
| `CMS / Build` | `npm ci`, `npm run test:security` e `npm run build` no Strapi oficial |
| `Security / Versioned Secret Scan` | PowerShell rastreado, controles sintéticos e Gitleaks histórico completo de develop/head PR; saída 42 bloqueia por finding, 2 por erro. US2 offline em etapa separada rejeita configuração inválida e sinaliza rotação pendente (3). Etapa da #109 renderiza `docker-compose.prod.yml` com placeholders `ci-only-*` e reprova (1) se backend ou Strapi publicarem fora do loopback, se PostgreSQL, Redis ou serviço desconhecido publicarem porta, se algum serviço usar `network_mode: host`, ou (2) em erro. Todos os profiles são renderizados |
| `Security / Dependency SCA` | CycloneDX/Trivy bloqueiam vulnerabilidades High/Critical não aceitas |
| `Frontend / Security E2E` | Playwright Auth/BFF/Tenant com backend simulado; não substitui integração Spring |
| `CI / Required Gate` | falha se qualquer check anterior falhar, for cancelado ou ignorado |

O perfil Maven `integration` inclui as classes em `src/test/java/**/integration`. Elas usam Testcontainers com `disabledWithoutDocker = false`, PostgreSQL real, Redis real e Flyway. O passo posterior aos testes inspeciona os relatorios Surefire e impede sucesso quando a suite de integracao nao executa de verdade.

A suíte de segurança frontend executa em `Frontend / Security E2E`. Lint/typecheck/build permanecem no job de qualidade. O scanner histórico e suas limitações estão em [secret-scanning-issue-106.md](secret-scanning-issue-106.md).

## Maven Central e cache · [#149](../specs/149-cache-maven/spec.md)

Build, integração e geração do SBOM usam [a mesma política](../scripts/ci/maven_ci.py). Cada comando tem uma execução inicial e até duas novas tentativas com esperas de 15 e 45 segundos. O limite vale para execuções do comando, além das tentativas internas dos clientes HTTP. O erro deve indicar transferência de artefato com HTTP 429 do Maven Central ou a mensagem específica de wget/curl ao baixar a distribuição oficial do Wrapper. Esta última não informa o status HTTP. O processo transmite as saídas e devolve o código final. Não se repetem falhas de testes, compilação ou Trivy.

A [action local](../.github/actions/maven-cache/action.yml) utiliza o SDK oficial @actions/cache instalado com npm ci, lockfile e scripts desabilitados. O SDK só existe na CI e seu lockfile entra na SCA. A chave exata considera plataforma, arquitetura, Java 25, job e conteúdo do POM, mvnw e configuração do Wrapper. Incrementar maven-v1 em cache.mjs ao mudar a política ou a família de imagens. O [escopo de cache do GitHub](https://docs.github.com/en/actions/reference/workflows-and-actions/dependency-caching) limita o reuso. Um cache criado por um PR não aquece automaticamente outros PRs. Por isso a CI também roda em push para `develop`: os mesmos jobs salvam o cache no escopo da `develop`, que os PRs contra ela conseguem restaurar. Cada push tem um grupo de concorrência próprio (por SHA): um merge seguinte não cancela nem descarta o anterior, e cada merge deixa evidência e salva o cache. No push para `develop` o gate se chama `CI / Post-merge Gate (develop)`, para não publicar `CI / Required Gate` no mesmo SHA de um PR de promoção `develop`→`main`.

Somente ~/.m2/repository e, na integração, ~/.m2/wrapper/dists são elegíveis. Não incluir settings.xml, tokens, logs ou target. Os containers Maven usam o UID do runner e montam apenas o repositório local de dependências em /repository. A restauração ocorre antes do Maven. O salvamento em caso de cache ausente ocorre após sucesso do comando e, na integração, dos relatórios. O SBOM é sempre regenerado e validado pelo Trivy. O serviço de cache é opcional. Indisponibilidade ou cache frio podem exigir downloads e um 429 persistente mantém o gate vermelho. Em regressão, invalidar a chave e reverter a integração por PR sem relaxar checks.

Validação local com `python3 -B scripts/ci/test_maven_ci.py` e `node --test .github/actions/maven-cache/cache.test.mjs`. No GitHub, conferir o salvamento e a restauração em duas execuções da mesma ref e chave.

## Branch protection

O nome a cadastrar como required status check nos rulesets de `develop` e `main` e:

```text
CI / Required Gate
```

Os sete checks detalhados permanecem visiveis para diagnostico, enquanto o gate agregado oferece um nome unico e estavel para a protecao. A configuracao do ruleset e a comprovacao de merge bloqueado pertencem a issue #41 e devem ser aplicadas somente depois que este workflow produzir ao menos uma execucao verde no GitHub.

## Diagnostico

- `startup_failure` antes da criacao dos jobs: confirmar que o workflow nao referencia actions externas; a organizacao permite somente actions e workflows locais.
- Falha antes dos testes de integracao em `docker info`: o runner nao oferece Docker; o job deve permanecer vermelho.
- Relatorio de integracao ausente ou com `Skipped`: investigar Testcontainers; nao remover a verificacao para obter verde.
- Falha Flyway/Hibernate: tratar a migration ou incompatibilidade de schema em issue propria.
- Falha frontend: executar localmente lint, typecheck e build com o lockfile atual.
- Falha de cache: caches aceleram a instalacao, mas os comandos continuam usando os lockfiles como fonte deterministica.

Os relatorios Surefire permanecem no workspace durante o job e seus resumos aparecem nos logs Maven. Logs nao devem conter credenciais reais.

## Responsabilidade unica por ambiente

- CI valida e gera artefatos; nao inicia a stack de desenvolvimento.
- Dockerfiles instalam dependencias e geram os artefatos das respectivas imagens.
- O Compose raiz somente orquestra imagens, volumes, configuracao e healthchecks.
- Restart de containers somente reinicia processos; instalacoes ocorrem em rebuilds.

O inventario e as evidencias da consolidacao estao em
`docs/auditoria-pipelines-issue-47.md`.

## Rollback

Se um erro do workflow bloquear merges, investigar o job, corrigir em branch dedicada e validar via PR ou workflow_dispatch. Registrar causa e recuperação. Não remover required checks, transformar falhas em skips ou usar bypass para obter integração.
