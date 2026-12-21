# Plano #137

[H1 e fontes](interview.md). Worktree isolado security/issue-137-strapi-dependencies em origin/develop f3426c2765777cf12450cc0c6909c3d3fa170647. H2 depois dos testes e evidências, antes da integração.

## Desenho e arquivos
Atualizar somente Backend/cms-strapi/package.json e package-lock.json no runtime. Concentrar evidências neste diretório. Usar npm 10 e Node 22.23.5. Subir o piso do Node para 22.20 devido a undici 8.13 (>=22.19) e ao binário opcional de LZMA Linux x64 (^22.20). Remover pins antigos que substituíam versões fornecidas pelo Strapi. Restringir overrides por major e atualizar cross-spawn no lockfile. Validar contra os testes existentes em tests/ e tests/integration/. Sem novo SDK, plugin ou serviço permanente.

## Constitution Check pré-tarefas

| ID | Aplicação e evidência |
|---|---|
| CON-01 | PASS. CMS editorial permanece fora de UI → BFF → Spring → PostgreSQL operacional. |
| CON-02 | PASS. Sem mudança no domínio ou na dívida de modularização. |
| CON-03 | PENDING. Verificar isolamento de identidade #103 e admin editorial com dados sintéticos. |
| CON-04 | N/A. Nenhuma regra de escala ou cobrança. |
| CON-05 | PENDING. Banco descartável sem dados reais. Validar migrações em cópia antes de promover. |
| CON-06 | PASS desenho. Sem novos endpoints ou comunicação. Verificar leitura e publicação existentes. |
| CON-07 | PENDING. Validar build e acesso administrativo. Sem redesign. |
| CON-08 | PENDING. Rastreabilidade no ledger e SCA da revisão. |
| CON-09 | PASS isolamento inicial. H2, checks e integração pendentes. |

## Risco e rollback
Dependências transitivas e possíveis migrations internas do Strapi exigem backup e ensaio em homolog antes de qualquer promoção. Em regressão, reverter o par manifest/lock por PR, validar compatibilidade do schema e restaurar snapshot apenas com autorização operacional. Manter bloqueio se riscos retornarem. Não remover controles de CI nem alterar a #136.

## Constitution Check após testes locais, antes de PR

| ID | Evidência |
|---|---|
| CON-01 | PASS. Só manifests do CMS e documentação da #137. |
| CON-02 | PASS. Dependências do fornecedor sem novos módulos da aplicação. |
| CON-03 | PASS nos testes de identidade #103, sem alteração de autorização. |
| CON-04 | N/A. Nenhuma regra de escala. |
| CON-05 | PASS local com banco efêmero. Ensaio com dados representativos ainda necessário antes de produção. |
| CON-06 | PASS nos casos HTTP existentes, sem mudança de contrato planejada. |
| CON-07 | PASS build e testes de API administrativa. Revisão visual não realizada. |
| CON-08 | PENDING. Testes locais e inventário registrados. SCA e React Router impedem aceite integral. |
| CON-09 | PENDING. Sem merge, promoção ou bypass. |

## Segunda fatia P05 — revisão prévia
CON-01/02 preservados pelo escopo dos manifests do CMS. CON-03/05 exigem testes com banco descartável e identidade sintética. CON-04/06/07 N/A, sem regras, contratos ou novas telas. CON-08/09 pendentes de evidências e CI no Draft. Limitar overrides aos consumidores 5.67.0 do peer ^6.30.3. Retirar os overrides ao atualizar o Strapi para versão com suporte nativo. Reverter os dois manifests juntos por PR em caso de regressão, mantendo o bloqueio de SCA.

## Revisão antes de atualizar o Draft #138
CON-01/02 PASS, somente manifests no produto. CON-03/05 PASS no escopo dos testes de identidade e dados sintéticos. Conferir backup e schema antes de qualquer promoção. CON-04/06/07 N/A pelos motivos acima. CON-08 parcial, ver T005 para divergência do npm e peer sem suporte. CON-09 pendente de CI e revisão, sem integração.

## P06 — antes da implementação
Base autorizada df12d8e do Draft #140. A troca direta quebra a carga de koa-session 7.0.2 em .args(). Adaptar as dez assinaturas no postinstall do npm e recompilar apenas a entrada nos dois formatos com o TypeScript já presente. Copiar o instalador nos três Dockerfiles antes do npm ci. Verificar versão e fonte e remover o patch assim que houver suporte nativo. Reverter em conjunto os manifests, instalador, testes e instruções Docker por PR se necessário, reabrindo o bloqueio do Zod 3.
CON-01/02 limitados ao CMS. CON-03/05 validar opções e identidade com PostgreSQL e dados sintéticos. CON-04/06/07 N/A, sem regras, contratos ou telas novas. CON-08 exige instalação limpa e SCA. CON-09 apenas Draft para develop, destino da CI, aguardando revisão.

### Revisão antes do Draft de P06
CON-01/02 escopo do CMS preservado. CON-03/05 testes de identidade e configuração aprovados em ambiente descartável. CON-04/06/07 N/A pelos motivos acima. CON-08 evidências em T006, sem aceite de risco. CON-09 envio em Draft aprovado pelo mantenedor após o ensaio isolado, sem merge. CI e revisão humana de integração pendentes.

## P07 — antes do patch
Retomada em 14d8b5c. T007 / FR-001 a FR-005. H1 para atualizações compatíveis no lock do CMS. Comparar audit completo e produção, dependências efetivas, testes e build. H2 após evidências, antes de publicar a revisão. Reverter somente o lock desta etapa por PR se necessário, mantendo o postinstall e repetindo SCA.
CON-01/02 CMS isolado. CON-03/05 validar a fronteira de identidade com dados sintéticos. CON-04/06/07 N/A sem alteração de regra, contrato ou tela. CON-08 aguardando evidências. CON-09 branch do #141 conforme pedido, sem merge.

### Revisão local de T007
CON-01/02 preservados no diff. CON-03/05 testes de identidade com dados sintéticos aprovados. CON-04/06/07 N/A conforme o escopo. CON-08 comparativo e limites registrados em tasks.md. CON-09 H2 e CI da nova revisão pendentes. Sem integração.

## P08 — antes da alteração

Base local e remota 026fa87 no PR #141. H1 em interview.md. T008 cobre FR-006 e SC-006. Restringir css-what a css-select, glob a @strapi/core e rimraf 6, broadcast-channel a react-query. Deixar glob resolver minimatch. Validar instalação limpa, integração com PostgreSQL descartável, consumidores, build, painel e SCA. Comparar com T007.

CON-01/02 PASS no desenho restrito ao CMS. CON-03/05 PENDING até validar identidade com dados sintéticos. CON-04/06/07 N/A por ausência de mudanças em regras, contratos ou interface. CON-08 PENDING até validações. CON-09 PENDING até revisão H2 e CI da revisão. Em caso de regressão, reverter o par manifesto e lock de T008 por PR e repetir os gates, considerando o retorno dos alertas de T007.

### Revisão local de T008

CON-01/02 PASS pelo diff restrito ao CMS e à especificação. CON-03/05 PASS nos testes de identidade com dados sintéticos. CON-04/06/07 N/A pelos motivos acima. CON-08 PASS local no escopo de SC-006 conforme [evidências](tasks.md). CON-09 PENDING para H2, publicação e CI. Nenhum aceite de risco ou autorização de merge.

## Revisão documental de 21/12/2026

A pedido do mantenedor, registrar T008 e a validação Docker T009 no [PR #141](https://github.com/DesignArtWorks/FullStack/pull/141) em Draft. Os registros P08 anteriores descrevem a situação antes da publicação. CON-01/02 PASS pelo isolamento do CMS. CON-03/05 PASS nos testes de identidade com dados sintéticos. CON-04/06/07 N/A sem novas regras, contratos ou interfaces. CON-08 PASS em d9e685b conforme [ledger](tasks.md) e [Docker](docker-141.md). CON-09 PENDING para revisão final, checks do novo SHA e integração.

### Riscos residuais

- Strapi 5.67.0 ainda declara React Router DOM 6 e a aplicação usa 7.18.8. Revalidar navegação, recarga e retorno por Settings. A segunda volta continuou em Overview no ensaio local. O teste HTTP Docker não cobre esse fluxo.
- O patch de koa-session exige scripts de instalação ativos, versão e hash de fonte conhecidos. Usar instalação limpa, sem reaproveitar volumes antigos de node_modules. Rever os overrides de T008 a cada atualização dos consumidores e retirar adaptações quando houver suporte nativo.
- O SIGBUS inicial do SWC não se repetiu. A causa permanece indeterminada. Acompanhar separadamente o alerta de build do Next.js 16.4.1 registrado em [T-CS01](../99-sca-revalidation/tasks.md).

## Rollback do PR #141

1. Antes de integrar, manter o Draft bloqueado se houver regressão. Após integração, usar PR corretivo sobre develop. Não reescrever histórico nem desativar gates.
2. Para falha isolada de T008, reverter 0c70931 ou o diff equivalente do manifesto e lock juntos. Reavaliar os 22 moderados do npm audit e as oito ocorrências médias do Trivy da base T007. Para T006, reverter em conjunto as mudanças de dfea64c, incluindo instalador, dependências e Dockerfiles. A configuração anterior reintroduzia alertas altos de Zod. Priorizar correção adiante se o retorno violar a política.
3. Para regressão ampla, identificar o SHA integrado e reverter o conjunto correspondente por PR, incluindo o lock do frontend se afetado. Conferir migrações e compatibilidade do banco com backup validado antes de qualquer retorno de versão. Ensaiar em homologação sem restaurar dados automaticamente.
4. Repetir instalação limpa, testes, builds Docker, verificação HTTP, navegação, SCA e CI completa. Bloquear integração com falhas ou riscos impeditivos. Registrar resultados e decisão na #137 e na #99.

## P09 — acompanhamento de R01

Em 21/12/2026, Wemerson aceitou temporariamente [R01](spec.md#r01) para develop. T010 registra a decisão e o vínculo com a #99. Na revisão até 20/01/2027, confrontar o peer declarado com a versão instalada, verificar se já é possível retirar os overrides e repetir SC-004. Reavaliar antes em caso de nova versão do Strapi ou regressão. Conferir login, publicação editorial, navegação, recarga e retorno por Settings. Não confundir a validação HTTP das imagens com o ensaio autenticado.

CON-01/02 PASS pelo escopo documental. CON-03/05 PASS pelas evidências anteriores de identidade e integração, sem alteração executável. CON-04/06/07 N/A sem mudança de regra, contrato ou tela. CON-08 PASS na [CI de 3b879ec](https://github.com/DesignArtWorks/FullStack/actions/runs/50889277595). CON-09 PENDING para checks da nova revisão e autorização específica de integração.
