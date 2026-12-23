# Evidências da #169
- T001 / FR-01 · Base 5f79f94. Trivy no package-lock.json retornou três HIGH, um em axios 1.20.0 e dois em domutils 2.8.0.
- T002 / FR-02 · Validar consumidores, testes e build.
- T003 / FR-03 · Conferir SCA e risco residual.

## Resultados em 23/12/2026
Branch local security/issue-169-strapi criada da develop 5f79f946bec3daa8cff0885d964feb11a5cf4d7a. Commit f3b91720d3e48ac8a3bb3bddca272c2e7084d800. Caminhos relativos a Backend/cms-strapi.

- [x] T001 / SC-01. package.json e package-lock.json. npm ci e npm ls --all com Node 22.23.5 e npm 10.9.9. @strapi/admin e @strapi/cloud-cli resolvem axios 1.21.0. html-webpack-plugin → pretty-error → renderkid → css-select 7.0.0 e htmlparser2 12.0.0 resolvem domutils 4.1.0. Nenhuma alteração de versão do Strapi 5.67.0.
- [x] T002 / SC-02. tests/strapi-dependencies.test.mjs reproduziu duas falhas com o override direto e passou após alinhar os consumidores. Os testes de axios usam adaptador local. npm run test:security passou 20/20. npm run build passou. npm run test:security:integration passou 5/5 no PostgreSQL 17 descartável, sem skips. Health 204 e painel compilado 200 com campos de login renderizados em navegador limpo. Sem autenticação humana ou uso da nuvem.
- [x] T003 / SC-03. Trivy 0.74.0 por digest da CI com a mesma base de 23/12 antes e depois. fs --scanners vuln --offline-scan --severity HIGH,CRITICAL --exit-code 1 --include-dev-deps e política .trivyignore.yaml inalterada. Três HIGH antes, zero HIGH/CRITICAL depois. npm audit reportou 15 ocorrências baixas na cadeia de koa, nenhuma moderada, alta ou crítica. Nenhuma exceção nova. Apenas CMS, sem combinar a correção Java da #168.

SHA-256 de package-lock.json na base · fbac24df8c67fc49366a04dc55899941a89f57d561d9aa42950b1db59046dfb6
SHA-256 após a correção · be42a4cf4040379d2a050528a45066fb402c5dd0eec78de5fecbf0755e2fcdbf

Sem push, PR da correção, merge ou deploy. O #167 continua em Draft. A #99 permanece aberta.
