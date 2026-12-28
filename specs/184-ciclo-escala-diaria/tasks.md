# Tarefas — ciclo mensal e escala diária

Spec: `184-ciclo-escala-diaria` | Issue: #184 | Modo: por fases

Nenhuma tarefa de código começa antes do H1.

## Fase 0 — Decisões

- [ ] T001 Resolver PROV-011 a PROV-015 e registrar o H1.

## Fase 1 — Base

- [ ] T002 Corrigir o tipo do setor no gatilho de capacidade mínima, com teste em PostgreSQL real e gatilho ligado (CON-04). Preferir issue e PR próprios.
- [ ] T003 Criar a migration, verificar duplicatas e remover a unicidade que inclui turnos cancelados (FR-003, FR-004, FR-007, FR-009).
- [ ] T004 Unificar a validação de jornada do ciclo e da escala diária, com limite semanal e repousos por data de vigência (FR-010, PROV-016). A atualização dos parâmetros legais também afeta a escala diária atual; preferir issue e PR próprios.

## Fase 2 — US1, MVP

- [ ] T005 Escrever os testes de domínio da substituição: hoje, passado, folga, pessoa removida, outra unidade (FR-002, FR-003, FR-008).
- [ ] T006 Implementar o cálculo da substituição em domínio puro (FR-002, FR-008).
- [ ] T007 Integrar à publicação em uma transação, com cancelamento de trocas, versão e auditoria (FR-001, FR-004, FR-006, FR-013).
- [ ] T008 Compartilhar o bloqueio por empresa e mês e recusar a geração em mês publicado (FR-011).
- [ ] T009 Recusar a mesma pessoa e dia em dois ciclos publicados (FR-012).
- [ ] T010 Retirar turnos substituídos das consultas e contagens (FR-003).
- [ ] T011 Testar integração: falha parcial, repetição, concorrência, duas empresas e gestor sem alcance (SC-001, SC-003 a SC-005).
- [ ] Parada H2: revisão humana do MVP.

## Fase 3 — US2

- [ ] T012 Permitir retificado para publicado e preservar a visão vigente durante a edição (FR-007).
- [ ] T013 Testar republicação no meio do mês e arquivamento (SC-002, FR-014).

## Fase 4 — US3 e entrega

- [ ] T014 Criar a prévia no backend, BFF e tela, com conflito 409 (FR-005).
- [ ] T017 Testar a recuperação após publicação com defeito, inclusive a primeira do mês, com status anterior de cada troca, estado do ciclo, dias já passados, recusa após edição, presença, troca, retificação ou arquivamento, e número da versão seguinte (FR-003, FR-004, FR-007).
- [ ] T015 Atualizar `OpenApiController` e documentação do contrato.
- [ ] T016 Executar lint, typecheck, build, testes, Docker, health e OpenAPI; anexar evidências à #37 e à #99.

## Ledger

| Tarefa | Status | Prova | Commit | PR / bloqueio |
| --- | --- | --- | --- | --- |
| Documentação da spec | Em revisão | Revisão documental | Ver PR | H1 pendente |
| T001 a T017 | TODO | Não executado | — | H1 pendente |

## Registro de revisão humana

| Checkpoint | Responsável | Decisão | Escopo liberado |
| --- | --- | --- | --- |
| Regra principal | Wemerson | Sobrescrever, só de hoje em diante (2026-12-28) | Documentação |
| H1 | Wemerson | PENDING | Nenhum código |
| H2 | Wemerson | PENDING | — |
