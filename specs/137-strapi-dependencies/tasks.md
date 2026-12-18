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
