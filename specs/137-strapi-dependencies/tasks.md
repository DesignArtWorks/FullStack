# Ledger #137

[Spec](spec.md) · [Plano](plan.md) · [Dossiê](interview.md)

- [x] T001, FR-003. Atualizar origin e isolar checkout em f3426c2. Hash inicial do diff local da #136 2353cd7a4b1ca09ba3df072e182b11581de6ca9492a2e040ab2486228fb2cded.
- [x] T002, FR-002. Base RED da #99 no PR #135 com 23 High e 2 Critical. Conferir metadata npm e H1 P03.
- [x] T003, FR-001. Atualizar o par de manifests, conferir resolução, testes e build.
- [x] T004, FR-002/003. Registrar riscos, SCA e comparação da #136. H2 após primeira fatia, sem inferir aprovação, merge ou deploy.

## Evidências locais de 17/12/2026

T003 / SC-001 PASS em Linux, Node 22.23.5 e npm 10.9.9. Strapi, plugin-cloud e plugin-users-permissions alinhados em 5.67.0. Os pins de Vite, tar, DOMPurify e Nodemailer que sobrepunham as versões do fornecedor foram retirados. Undici 6 restrito à série 6, permitindo 8.13.0 no core. Semver 7 restrito a 7.8.6. Atualização compatível do cross-spawn no lockfile. Sem --force ou alteração no Trivy.

| Verificação no CMS | Evidência |
|---|---|
| npm ci --offline --no-fund --no-audit | 1476 pacotes, scripts de instalação habilitados |
| npm ls --all | exit 0 |
| npm run test:security | 13/13, zero skips |
| npm run build | TypeScript e painel aprovados na repetição após interrupção |
| npm run test:security:integration | 5/5 TAP, zero skips. PostgreSQL 17 descartável e dados sintéticos. Identidade, painel e publicação editorial preservados nos casos testados |
| npm sbom --sbom-format=cyclonedx --package-lock-only --offline | 1631 componentes. Lock SHA-256 2e982e597607a2098f51556f4271042574fed88d11e4275773a1f59935d3e051 |

T004 / SC-002 PENDING. Comparação do CycloneDX com as versões de correção do relatório fornecido (#139, mesma contagem na [CI #140](https://github.com/DesignArtWorks/FullStack/actions/runs/50098631897/job/154463957418)). Esta comparação cobre só os alertas conhecidos. Não equivale a um novo resultado Trivy ou npm audit.

| Consumidor e pacote | Base → resolução | Ocorrências anteriores | Situação |
|---|---|---:|---|
| execa e cross-env → cross-spawn | 7.0.6 → 7.1.2 | 3 | atende às versões do relatório |
| Strapi → vite | 6.4.4 → 6.4.6 | 1 | atende |
| cloud-cli e data-transfer → tar | 7.5.21 → 8.1.5 | 18 | atende pela atualização dos consumidores |
| content-manager → dompurify | 3.4.17 → 3.5.0 | 1 | atende |
| data-transfer → ws | 8.21.2 → 8.23.0 | 1 | atende |
| react-router-dom → react-router | 6.30.6 → 6.30.6 | 1 | bloqueado. [GHSA-x8j4-g9rr-8j87](https://github.com/advisories/GHSA-x8j4-g9rr-8j87) indica correção em 7.18.3, fora do peer ^6.30.3 de Strapi |

Outras pendências citadas na #137: koa-session requer Zod 3.25.76 nesta árvore (reconciliar fontes conforme #134), css-select usa css-what 6.2.2, data-transfer usa stream-json 1.9.1. Glob 7.2.3/13.0.7 e minimatch 10.2.5 permanecem. Cloud CLI já usa minimatch 11.0.10. Aguardar atualização compatível dos consumidores ou decisão formal. Sem supressão ou aceite presumido.

SC-003: worktree distinto. Os 40 caminhos locais da #136 foram preservados. Edições paralelas observadas no manifest do CMS da #136 não foram revertidas nem incluídas aqui. Não confundir versões das branches. O PR #135 só se beneficia após integração e atualização da base.

## H2 — 17/12/2026

Implementação dd28bc5973330a9b20cea84add73860d3b8db59e em security/issue-137-strapi-dependencies. Após apresentação de 18 testes aprovados, build, cobertura de versões de 24 das 25 ocorrências anteriores e pendência do React Router, o responsável decidiu “Abrir PR em Draft, sem merge”. Autoriza publicação e revisão, sem aceite do risco, integração ou promoção.

- [x] T005, P05 / FR-004. Validar Router 7 no painel, instalação limpa, testes, build e SCA. Atualizar somente o Draft #138.

## Evidências de 18/12/2026 — T005, FR-004, P05

Implementação d3b3e8a3f42832987958ef214cc2a9b04dd95658 no [Draft #138](https://github.com/DesignArtWorks/FullStack/pull/138).

- SC-001. Node 22.23.5, npm 10.9.9, npm ci (1477 pacotes), npm ls --all, npm run test:security (13/13), npm run test:security:integration (5/5), zero skips, npm run build e git diff --check aprovados. Sem script de lint no CMS. O build avisa que o Strapi exige Router DOM 6. Os 11 overrides de peer valem somente para consumidores Strapi 5.67.0 e usam a versão direta.
- SC-004. SBOM CycloneDX do lockfile com uma ocorrência de cada pacote react-router e react-router-dom, ambos 7.18.8. Teste local de navegador Chromium em npm run develop e npm run start com PostgreSQL 17 descartável. Health 204, admin 200, primeiro administrador sintético, login em novo contexto, Content Manager, recarga de rota interna, Settings, API Tokens e Voltar para Overview. Sem erros JS. O primeiro teste esperava sair das configurações com Voltar. O redirecionamento de /admin/settings para application-infos pode manter a visão geral. Reproduzido também em f3cecc1 com Router 6.30.6 em develop. Retorno pelo menu validado. A amostra não cobre todos os plugins ou suporte do fornecedor.
- SC-002 parcial. Trivy 0.74.0 pelo digest e opções da CI sobre Backend/cms-strapi incluindo dev, 0 High/Critical. npm audit retornou 27 moderados, 3 altos e 0 críticos. O Router saiu do relatório. Os altos são zod 3.25.76 sob koa-session (GHSA-mrhx-c7xc-m3w5), koa-session e @strapi/core por propagação. Reconciliar com #134. Sem exceções novas. CI, avaliação do peer e pendências do npm continuam necessárias para integração.
- SC-003. SHA-256 do git diff HEAD --binary e inventário de arquivos não rastreados iguais na #136 antes e depois dos testes. Nenhum acesso ao banco de desenvolvimento. T004 e T005 registram execução e evidências, sem declarar Done.

- [x] T006, FR-005 / SC-005. Validar a adaptação de koa-session nos dois formatos, testes, build e SCA.

### T006 · FR-005 / SC-005 · 18/12/2026
Implementação dfea64cc597cca8b2b30dee4056c4592e38dcd3d sobre df12d8e do #140, branch security/issue-137-koa-session-zod4. P06 permite validação em Draft antes da revisão de integração.

- RED com Zod 4.6.7 sem adaptação. Os dois testes de importação falharam em .args(). GREEN com scripts/patch-koa-session.mjs no postinstall. Node 22.23.5, npm 10.9.9, npm ci, npm ls --all e node --check nos novos arquivos passaram. Sem script de lint no CMS.
- npm run test:security 16/16 e npm run test:security:integration 5/5 sem skips. PostgreSQL 17 descartável. npm run build aprovado. Em develop e start, Chromium confirmou health 204, admin 200, cadastro e login sintéticos, Content Manager, recarga e Settings sem erros JS. Persiste o redirecionamento registrado em T005.
- Instalação NODE_ENV=production com npm ci --legacy-peer-deps simulando a camada de dependências dos Dockerfiles. As duas entradas e os dois arquivos de tipos tiveram hashes idênticos após reinstalação e reaplicação do instalador final. Alteração simulada da fonte recusada em cópia temporária. Imagens Docker completas não construídas.
- npm audit e npm audit --omit=dev reportaram 0 altos, 0 críticos e 28 moderados (exit 1). Saíram Zod e koa-session. O core passou a moderado. Trivy 0.74.0 pelo digest da CI, banco de 18/12/2026, com dev e sem supressões, 0 High/Critical no CMS. Não confundir com resolução de todos os moderados.
- Manter o alerta de compatibilidade de React Router 7 e a revisão do Next.js. Não usar --ignore-scripts. O SHA-256 protege a transformação contra divergência da fonte. Ao atualizar o fornecedor, revisar FR-005 e remover a adaptação quando possível.

- [x] T007, P07. Comparar os moderados de T006 com a árvore corrigida, validar SC-001 a SC-005 e registrar limites.

### T007 · P07 · validação de 18 e 19/12/2026

Patch d79b06c857ca9f2687af693c497c78b26a5e3f16 em security/issue-137-koa-session-zod4 sobre 14d8b5c do [PR #141](https://github.com/DesignArtWorks/FullStack/pull/141). Apenas package-lock.json no CMS. Nenhum override novo, downgrade, --force ou alteração no postinstall de T006.

| Pacote | Antes | Depois |
|---|---|---|
| ajv sob fork-ts-checker-webpack-plugin | 6.12.6 | 6.15.0 |
| fast-uri | 3.1.7 | 3.1.9 |
| postcss-selector-parser | 7.1.0 | 7.2.1 |
| semver sob normalize-package-data | 5.7.2 | 5.7.3 |
| terser | 5.51.2 | 5.51.4 |
| yaml | 1.10.2 | 1.10.3 |

O npm audit fix em cópia falhou ao resolver $react-router-dom. Usado npm update direcionado com --package-lock-only na cópia. O npm manteve terser. Recalculada apenas essa entrada transitiva com npm install --package-lock-only após retirar sua resolução anterior na cópia. cssesc saiu da árvore por mudança nas dependências do parser. Instalação e testes finais com scripts habilitados.

- Node 22.23.5 e npm 10.9.9. npm ci e npm ls --all aprovados. npm run test:security 16/16 e npm run test:security:integration 5/5, sem skips. npm run build aprovado, mantendo o aviso de peer do React Router 7.18.8. Não há script de lint do CMS.
- Painel em start e develop com Chromium, contas sintéticas e bancos PostgreSQL 17 descartáveis. Health 204, admin 200, login, Content Manager, recarga, Settings e Voltar entre subpáginas. Nenhum erro JS. Permanece o redirecionamento da visão geral documentado em T005.
- npm audit e npm audit --omit=dev com 28 → 22 pacotes moderados, ambos com exit 1. Zero altos ou críticos. As URLs distintas dos avisos caíram de 18 para 7. Os 22 pacotes incluem 19 que herdam os avisos. Repetição de 19/12 com os mesmos resultados finais.

#### Limites das correções compatíveis

| Família | Origem e limite |
|---|---|
| css-what 6.2.2 | html-webpack-plugin → pretty-error → renderkid → css-select 4.3.0 aceita ^6.0.1. Correção em 8.1.0. |
| glob 13.0.7 e 7.2.3 | @strapi/core fixa 13.0.7, @strapi/admin usa rimraf 6.1.3 e react-query → broadcast-channel → rimraf 3.0.2 traz a série 7. Correção em 14.0.6. |
| minimatch 10.2.5 | glob 13 aceita ^10.2.2. Para cobrir os dois avisos é necessário pelo menos 11.0.8 na próxima série. |

Aguardar versões compatíveis dos consumidores ou tratar as mudanças de major separadamente. Sem aceite de risco. A indicação de retorno do Strapi a 5.40.0 pelo npm não foi aplicada.

Trivy 0.74.0 por digest da CI, incluindo dev e sem exceções. Mesma base de 19/12/2026 13h11 UTC nos dois locks. 16 → 8 ocorrências médias e zero altas ou críticas. Uma ocorrência de glob é contada em duas versões. O gate local High/Critical também passou em 18/12.

### T008 · P08 · RN-137-006 → FR-006 → SC-006 · 19/12/2026

- [x] Aplicar e validar localmente o patch aprovado sobre 026fa87. Commit 0c70931f7ed77ba12c101fdf895d928f7ad5b146 em Backend/cms-strapi/package.json e package-lock.json. Strapi 5.67.0 preservado. Nenhuma alteração no checkout da #136 segundo a comparação dos hashes do diff e arquivos não rastreados.
- [x] H2 para publicar 0c70931 e d9e685b em Draft e acompanhar a CI. SC-002 PASS nessa revisão conforme o registro abaixo. A autorização não inclui integração.

| Consumidor | Decisão e validação local |
|---|---|
| css-select 4.3.0 | css-what 8.1.0. Seleção com classe, atributo e pseudo-classe e renderização pelo pretty-error passaram. |
| @strapi/core 5.67.0 e rimraf 6.1.3 | glob 14.0.9 resolve minimatch 11.0.19 nessas duas cadeias. Busca, correspondência e remoção por padrão passaram em diretórios temporários. Sem substituição global de minimatch. |
| react-query 3.39.3 | broadcast-channel 7.4.0 remove a cadeia rimraf 3 → glob 7. Dois QueryClients sincronizaram dado sintético. |

O ensaio com glob global falhou ao chamar a API de callback do consumidor legado. O ensaio com broadcast-channel 5.5.1 manteve dois alertas associados a @babel/runtime. Os testes específicos de consumidores e navegador foram ensaios locais avulsos, fora das suítes da CI.

Node 22.23.5 e npm 10.9.9. npm ci e npm ls --all passaram. npm run test:security 16/16 e npm run test:security:integration 5/5 com PostgreSQL 17 descartável e zero skips. tsc --noEmit --incremental false e npm run build passaram. CMS sem script de lint. Sem mudança no Spring Boot.

npm run start e npm run develop responderam 204 em /_health e 200 em /admin. Cadastro sintético, login, Content Manager, recarga e Settings passaram sem erro JS observado. Ao voltar pela segunda vez, o redirecionamento manteve Overview em ambos os modos. Tipos gerados por develop excluídos do patch.

SCA local do CMS comparada com T007. npm audit e npm audit --omit=dev caíram de 22 moderados para zero alertas. Trivy fs 0.74.0 pelo digest da CI, base de 19/12 às 13h11 UTC, com dependências de desenvolvimento, sem exceções e sem node_modules, passou de oito médias para zero médias, altas ou críticas no lock. Sem --force.

Risco residual de incompatibilidade fora dos fluxos validados pelas versões principais impostas. O peer de react-router-dom ^6.30.3 declarado pelo admin continua divergente da série 7 usada. Revalidar os overrides a cada atualização dos consumidores. Rollback no [plano](plan.md).

## Revisão do PR #141 em 21/12/2026

- [x] T008 · FR-006 / SC-006 e SC-002. O mantenedor autorizou na conversa a publicação em Draft dos dois commits. A [CI de d9e685b](https://github.com/DesignArtWorks/FullStack/actions/runs/50571019634) aprovou os oito jobs sem skips, incluindo [SCA](https://github.com/DesignArtWorks/FullStack/actions/runs/50571019634/job/156042732611), [CMS](https://github.com/DesignArtWorks/FullStack/actions/runs/50571019634/job/156042732659) e Required Gate. O resultado de zero alertas do npm audit e do Trivy a partir de MEDIUM é local e específico do CMS. O gate de dependências da CI cobra HIGH e CRITICAL conforme a política da #99.
- [x] T009 · FR-001/003/005/006. Validar [três imagens Docker](docker-141.md) do mesmo SHA. 16 testes unitários e 5 de integração por imagem, sem skips. Health 204, painel, scripts e inicialização administrativa 200. A evidência substitui a limitação de T006 sobre builds Docker. Não houve deploy.
- [ ] Revisar riscos e coletar decisão humana de integração. Conferir os checks do SHA mais recente. O #141 inclui o #140 e os patches dos PRs #138 e #139. Somente R01 tem aceite temporário conforme P09. Sem merge, promoção ou encerramento da #137.

A atualização de 21/12 altera somente documentação. Conferidos o relatório, o histórico, a CI, os links locais e o diff. Sem repetição local das suítes por ausência de alteração executável. [Riscos e rollback](plan.md#rollback-do-pr-141).

## T010 · P09 · FR-002/004 · 21/12/2026

- [x] Registrar [R01](spec.md#r01). SC-004 validado nos fluxos testados com exceção temporária do peer para develop. Responsável Wemerson, revisão até 20/01/2027. A [CI de 3b879ec](https://github.com/DesignArtWorks/FullStack/actions/runs/50889277595) passou em 8/8 jobs. O aceite não substitui testes ou aprovação de merge.
- [x] Reconciliar a sétima dependência da #137. Em develop f3426c2, @strapi/data-transfer 5.56.0 exigia stream-json 1.9.1. No lock do #141, @strapi/data-transfer 5.67.0 deixou de exigi-lo e não há resolução de stream-json. A atualização do consumidor eliminou a dependência sem override. Esta verificação corrige a pendência histórica de T004.
- A evidência da CI do novo SHA fica na [#99](https://github.com/DesignArtWorks/FullStack/issues/99), junto ao vínculo com o [PR #141](https://github.com/DesignArtWorks/FullStack/pull/141), evidências, riscos e rollback. Consultar o comentário de T010 pelo SHA publicado.
