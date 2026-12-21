# Validação Docker do CMS no PR #141

**Resultado** — As três imagens passaram após repetir o build de desenvolvimento. Foram 21 testes por imagem, 63 execuções dos mesmos 21 casos, sem falhas ou skips. Consulte o [ledger](tasks.md) e o [plano de reversão](plan.md#rollback-do-pr-141).

[Revisão d9e685b](https://github.com/DesignArtWorks/FullStack/commit/d9e685bd6e6d01d2460fd3db9b7525be03068992) em 19/12/2026, horário de Brasília. Strapi 5.67.0, Zod 4.6.7, Node 22.24.0, Linux x86_64.

Cada build usou o conteúdo versionado de Backend/cms-strapi, sem arquivos externos ou ajustes nos Dockerfiles. Base node:22-alpine com digest sha256:83d923b3c7447fd998cbada9d918d67f64efc7375a104f4ce681f0e8cd496400.

Cada execução usou um PostgreSQL 17 temporário em tmpfs e uma rede Docker interna sem portas publicadas. A suíte de integração e a primeira inicialização receberam bancos distintos e dados sintéticos. O comando padrão da imagem rodou como node (UID 1000).

Foram executados npm run test:security e npm run test:security:integration. A verificação HTTP exigiu health 204, HTML do painel e scripts JavaScript com conteúdo e tipo corretos, além de /admin/init sem administrador preexistente. O último número em cada registro é a quantidade de tabelas públicas no banco de inicialização.

## Desenvolvimento

```text
sha256:9404796df4fe30b976633a65a8b1b17e895c66a26292759343831d5bd56aef60 node [npm run develop]
v22.24.0 Zod 4.6.7
# tests 16
# suites 0
# pass 16
# fail 0
# cancelled 0
# skipped 0
# todo 0
# duration_ms 673.712248
# tests 5
# suites 0
# pass 5
# fail 0
# cancelled 0
# skipped 0
# todo 0
# duration_ms 18398.733837
node v22.24.0 uid 1000 env development
/_health 204
/admin 200
JS /admin/@vite/client 200 text/javascript
JS /admin/.strapi/client/app.js 200 text/javascript
/admin/init 200
89
```

## Homologação

```text
sha256:af91bac04c367d3a17680499e137b62de641157ab6a06e1698dc2eb4b914a0f7 node [npm run start]
v22.24.0 Zod 4.6.7
# tests 16
# suites 0
# pass 16
# fail 0
# cancelled 0
# skipped 0
# todo 0
# duration_ms 711.966221
# tests 5
# suites 0
# pass 5
# fail 0
# cancelled 0
# skipped 0
# todo 0
# duration_ms 5680.984151
node v22.24.0 uid 1000 env production
/_health 204
/admin 200
JS /admin/strapi-D9C5pO5B.js 200 application/javascript; charset=utf-8
/admin/init 200
89
```

## Produção local

```text
sha256:2a8d838a4009ede194c93f02bc16bf7d650bd3e27e9aff73fc5b0402067e836e node [npm run start]
v22.24.0 Zod 4.6.7
# tests 16
# suites 0
# pass 16
# fail 0
# cancelled 0
# skipped 0
# todo 0
# duration_ms 617.261226
# tests 5
# suites 0
# pass 5
# fail 0
# cancelled 0
# skipped 0
# todo 0
# duration_ms 5401.930227
node v22.24.0 uid 1000 env production
/_health 204
/admin 200
JS /admin/strapi-D9C5pO5B.js 200 application/javascript; charset=utf-8
/admin/init 200
89
```

## Limites

A primeira instalação de desenvolvimento terminou com SIGBUS no postinstall de @swc/core 1.16.2. A repetição padrão e o ensaio com 1 GiB de memória compartilhada passaram. O erro não se reproduziu com o pacote isolado em Alpine ou Debian. Causa não determinada.

Permanece o aviso do Strapi sobre React Router DOM 7.18.8 fora da faixa ^6. O bootstrap detectou conteúdo parcial nos bancos novos e não executou carga destrutiva. A checagem HTTP não cobre navegação autenticada em navegador. Não houve implantação, mudança no código ou merge.

Os identificadores acima são os IDs locais das imagens, sem publicação em registry. Cada build executou o postinstall do CMS. Os testes de sessão verificaram Zod 4.6.7 e as entradas CommonJS e ESM. Homologação e produção usaram NODE_ENV=production. Os recursos temporários foram removidos. Os IDs, horários de início e contadores de reinício do postgres-dev e escala-redis permaneceram iguais, ambos saudáveis.
