# Tarefas — 99-sca-revalidation

Spec [spec.md](spec.md); plano [plan.md](plan.md); dossiê [interview.md](interview.md). P01 autoriza SCA/patch compatível; H2 pendente.

- [x] T001 — FR-001: ler governança, issues e manifests; fetch/branch. Base 28488b6; registry consultado em 16/11.
- [x] T002 — FR-001: baseline Trivy sem exceções PASS: Maven/CMS/frontend, zero High/Critical. DB 16/11/2026; [research.md](research.md).
- [x] T003 — FR-002: duas exceções removidas; nenhum patch compatível novo necessário/disponível. Trivy com `.trivyignore.yaml` vazio PASS para os dois locks. Manifests/locks preservados; diff/links PASS.
- [ ] T004 — FR-003: apresentar diff/resultado H2, CON pré-PR, publicar evidências autorizadas; commit/PR/merge distintos.

Não há commit/PR desta fatia ainda. #106 e #109 não são concluídas por estas tarefas. O gate global #99 continua PENDING.

## Validações e limites

- Baseline SCA: PASS, três componentes, sem nenhuma supressão.
- Política versionada após edição: PASS, CMS/frontend, mesma DB; nenhuma vulnerabilidade suprimida.
- Markdown links e `git diff --check`: PASS.
- Gitleaks v8.24.2/digest do CI: harness de padrões/exceções e harness de história/refs/erros PASS; história completa de origin/develop e HEAD 28488b6 PASS, zero findings não excepcionados. Falhas impressas pelos controles negativos são esperadas; exit final 0.
- Runtime/testes de aplicação/lint/build/Docker health: N/A para esta fatia sem alteração de aplicação, manifests ou locks; continuam obrigatórios no gate global #99 e no CI do PR.
- `.gitignore` recebeu alteração concorrente para ignorar um env local; preservada e excluída da entrega. Nenhum conteúdo do env foi lido ou publicado.
- H2 e decisões #106/#109 aguardam resposta humana. Não executar fase dependente por silêncio.

- [x] T-CS01 — FR-001/002/003. Resolver cross-spawn 7.x, validar lock congelado, E2E, lint, typecheck, build e SCA.

## T-CS01 — 18/12/2026, implementação 19f641a676c72c522a6ef66d877ccf76d07df402

- FR-001. Os dois logs enviados pelo mantenedor e a [CI do Draft #138](https://github.com/DesignArtWorks/FullStack/actions/runs/50393302931/job/155476658063) apontam CVE-2026-137197, CVE-2026-137198 e CVE-2026-137199 em cross-spawn 7.0.6 no pnpm-lock.yaml da aplicação principal. Os avisos de hash do SBOM Java não causaram a saída 1.
- FR-002. Node 26.13.1 e pnpm 10.33.3 em Frontend/web-app3/escala. pnpm update cross-spawn --depth 5 --lockfile-only --ignore-scripts mudou quatro linhas. pnpm install --frozen-lockfile aprovado. pnpm why cross-spawn mostrou apenas 7.1.2 via eslint 9.39.4. Sem override ou mudança no manifesto.
- FR-003. pnpm run lint (0 erros, 77 avisos), pnpm run typecheck e git diff --check passaram. O alerta do Next.js 16.4.1 interrompeu o primeiro build e o primeiro servidor da suíte E2E. Repetição sem desativar verificações passou em pnpm run build (55 páginas) e pnpm run test:e2e:ci (12/12 Chromium). O alerta persiste e pode interromper execuções limpas. pnpm audit retornou 19 moderados, 0 altos/críticos. Avaliar o patch do Next separadamente.
- Trivy 0.74.0 fixado pela CI, DB atualizada 2026-12-18T19:11:35Z. Mesmo banco para os dois locks com dev e sem supressões. Antes 1 crítico e 2 altos (exit 1), depois zero (exit 0). Diretório completo do frontend com a política da CI também zero. Sem revalidação global do monorepo nesta fatia.
- H2 aprovado para publicação em Draft e acompanhamento da CI, sem merge. O PR #138 continua em Draft no SHA 6d88876. A correção só alcança esse PR após integrar e atualizar a base.

## Retomada de 23/12/2026 — eslint-config-next 16.5.2

- [ ] T007 — FR-005: alinhar versão, regenerar lock e validar. Falta E2E.
- [ ] T008 — FR-005: commit e PR Draft autorizados (P08); CI, revisão e merge pendentes.

### Evidências T007

- `pnpm install --lockfile-only --ignore-scripts` e `pnpm install --frozen-lockfile`: PASS, pnpm 10.33.3, Node 26.13.1. O lock muda apenas `eslint-config-next` e `@next/eslint-plugin-next`.
- `pnpm lint`: PASS, 0 erros/77 avisos. `pnpm typecheck`: PASS. `NODE_ENV=production pnpm build`: PASS.
- `pnpm test:e2e:ci`: PENDING, Chromium do Playwright 1.63.0 não instalado nesta máquina.
- `pnpm audit`: FAIL, 1 moderado, GHSA-8g6g-w2rq-xcmc em `sanitize-html` 2.18.1 (corrigido em 2.18.2). Preexistente em develop e fora deste diff.
- `experimental.agentUpgrade`: `"security"` já é o padrão no Next.js 16.5.2 (`config-shared.js`); configuração explícita desnecessária.
- Loop 307 de `/login`, registrado em a2c9cb0 como bloqueio: reproduzido no build de produção com `next start --hostname 127.0.0.1`, afetando também `/`. Sem `--hostname` e com `--hostname 0.0.0.0`, `/` e `/login` respondem 200. Backend simulado; não validado em ambiente implantado.
