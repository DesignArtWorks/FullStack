# Tarefas — ciclo mensal e escala diária

Spec: `184-ciclo-escala-diaria` | Issue: #184 | Modo: por fases

H1 aprovado em 2026-12-28. H2 aprovado em 2026-12-28, antes do início das fases 3 e 4.

## Fase 0 — Decisões

- [x] T001 Resolver PROV-011 a PROV-015 e registrar o H1.

## Fase 1 — Base

- [x] T002 Corrigir o tipo do setor no gatilho de capacidade mínima, com teste em PostgreSQL real e gatilho ligado (CON-04). Preferir issue e PR próprios.
- [x] T003 Criar a migration, verificar duplicatas e remover a unicidade que inclui turnos cancelados (FR-003, FR-004, FR-007, FR-009).
- [x] T004 Unificar a validação de jornada do ciclo e da escala diária, com limite semanal e repousos por data de vigência (FR-010, PROV-016). A atualização dos parâmetros legais também afeta a escala diária atual; preferir issue e PR próprios.

## Fase 2 — US1, MVP

- [x] T005 Escrever os testes de domínio da substituição: hoje, passado, folga, pessoa removida, outra unidade (FR-002, FR-003, FR-008).
- [x] T006 Implementar o cálculo da substituição em domínio puro (FR-002, FR-008).
- [x] T007 Integrar à publicação em uma transação, com cancelamento de trocas, versão e auditoria (FR-001, FR-004, FR-006, FR-013).
- [x] T008 Compartilhar o bloqueio por empresa e mês e recusar a geração em mês publicado (FR-011).
- [x] T009 Recusar a mesma pessoa e dia em dois ciclos publicados (FR-012).
- [x] T010 Retirar turnos substituídos das consultas e contagens (FR-003).
- [x] T011 Testar integração: falha parcial, repetição, concorrência, duas empresas e gestor sem alcance (SC-001, SC-003 a SC-005).
- [x] Parada H2: revisão humana do MVP.

## Fase 3 — US2

- [x] T012 Permitir retificado para publicado e preservar a visão vigente durante a edição (FR-007).
- [x] T013 Testar republicação no meio do mês e arquivamento (SC-002, FR-014).

- [x] T018 Exibir treinamento e curso publicados ao colaborador, sem criar turno (FR-008).

## Fase 4 — US3 e entrega

- [x] T014 Criar a prévia no backend, BFF e tela, com conflito 409 (FR-005).
- [x] T017 Testar a recuperação após publicação com defeito, inclusive a primeira do mês, com status anterior de cada troca, estado do ciclo, dias já passados, recusa após edição, presença, troca, retificação ou arquivamento, e número da versão seguinte (FR-003, FR-004, FR-007).
- [x] T015 Atualizar `OpenApiController` e documentação do contrato.
- [ ] T016 Executar lint, typecheck, build, testes, Docker, health e OpenAPI; anexar evidências à #37 e à #99.

## Ledger

| Tarefa | Status | Prova | Commit | PR / bloqueio |
| --- | --- | --- | --- | --- |
| T001 | DONE | Q003 em [interview.md](interview.md) | Este PR | — |
| T002 | DONE | `CycleShiftPublicationHttpIntegrationTest`, casos #199 e capacidade mínima, com o gatilho ligado | 60d1afe | #199 |
| T004 | DONE | `LaborRuleEngineTest` | ae422f8 | Revisão trabalhista das exceções pendente |
| T003, T005 a T010 | DONE | `CyclePublicationPlannerTest` (11 casos) e testes HTTP | 0d423d0, be3573f | — |
| T011 | DONE | `CycleShiftPublicationHttpIntegrationTest` (14 casos): falha, repetição, simultaneidade, duas empresas e alcance do gestor | 0d423d0, be3573f | — |
| T012, T013 | DONE | `CycleRepublicationHttpIntegrationTest`: republicação no meio do mês, visão anterior durante a edição e arquivamento | Este PR | — |
| T018 | DONE | Mesmo teste, por dia e versão; Playwright `bff-contract` | Este PR | — |
| T014 | DONE | Mesmo teste: perdas, nenhuma gravação, conflito e alcance; Playwright `bff-contract` | Este PR | — |
| T017 | DONE | Mesmo teste e `CyclePublicationUndoPlannerTest` (4 casos) | Este PR | — |
| T015 | DONE | `OpenApiController` | Este PR | — |
| T016 | PARTIAL | Evidências abaixo | Este PR | Imagem Docker e anexos à #37 e à #99 pendentes |

### Evidências do MVP, 2026-12-28

- Backend, `-Pintegration test` com PostgreSQL e Redis em contêiner: 269 testes, 0 falhas, 0 erros.
- Frontend: typecheck e build aprovados; Playwright com backend simulado, 24 de 24.
- Aplicação real em perfil de desenvolvimento: criar ciclo, aplicar 5x2, salvar, receber a recusa por falta de horário, definir o padrão, ajustar um dia e publicar. O banco ficou com 23 turnos em março de 2027, um deles no horário ajustado.
- Correções necessárias para a tela funcionar, anteriores a esta spec (c4b693e): páginas renderizadas no servidor sem dados (PROV-019) e avisos do `sonner` não exibidos. A grade também enviava o identificador interno da pessoa em vez do público (0d423d0).

### Evidências das fases 3 e 4, 2026-12-28

- Backend, `-Pintegration test` com PostgreSQL e Redis em contêiner: 286 testes, 0 falhas, 0 erros.
- Frontend: typecheck, build e lint dos arquivos alterados aprovados. Playwright com backend simulado: 25 de 26 na suíte completa; o caso restante tinha um seletor ambíguo no próprio teste e passou depois de corrigido. Em execuções parciais com o servidor recém-iniciado, o primeiro login falhou, inclusive em um teste anterior a esta mudança.
- Aplicação real em perfil de desenvolvimento, com navegador: publicar, retificar, editar um turno, ver a perda na prévia, mudar a escala com a prévia aberta, receber o conflito, republicar e desfazer. O banco ficou com a versão 1 vigente, a 2 desfeita e os 22 turnos anteriores ativos. O colaborador viu o treinamento publicado.
- O calendário do colaborador só carregava o mês atual; passou a carregar o período navegado, sem o que um mês futuro publicado não aparecia.

### Limites conhecidos

- Os adapters em `src/infrastructure/adapters` que enviam só Bearer pelo servidor, como o resumo do painel, continuam recebendo 401. Correção em issue própria.
- Turno que atravessa a meia-noite não é aceito, como já ocorre na escala diária.
- A escala 6x1 passa a ser recusada para datas a partir de 2026-12-16, também na escala diária.
- Desfazer uma troca já aplicada devolve os dois dias, mesmo em meses diferentes. O turno devolvido passa pelas mesmas regras de lotação e jornada; se violar alguma, a publicação é recusada com o motivo.

## Registro de revisão humana

| Checkpoint | Responsável | Decisão | Escopo liberado |
| --- | --- | --- | --- |
| Regra principal | Wemerson | Sobrescrever, só de hoje em diante (2026-12-28) | Documentação |
| H1 | Wemerson | APPROVED (2026-12-28, Q003) | MVP, T002 a T011 |
| H2 | Wemerson | APPROVED (2026-12-28, cartão "Aprovar e seguir") | Fases 3 e 4 |
