# Especificação — ciclo mensal e escala diária

Spec: `184-ciclo-escala-diaria` | Issue: #184 (filha da #37) | Data: 2026-12-28 | Estado: H1 e H2 aprovados, fases 3 e 4 em revisão no PR

Dossiê: [interview.md](interview.md), confirmado no H1.

## Problema, ator, valor e origem

Publicar o ciclo mensal só muda o status. A escala diária (`work_shifts`), usada pelo colaborador, pelas trocas e pelo painel, vem de outro caminho. O gestor pode publicar um mês que o colaborador não vê. Ponto e relatório de folha não leem nenhuma das duas escalas hoje. Não há evidência de divergência em dados reais.

## Histórias priorizadas

### US1 — Publicar e ver a mesma escala (P1, MVP)

Como gestor, quero que a publicação grave a escala diária para que a equipe veja o que publiquei.

- Dado um ciclo válido e um mês sem turnos, quando publico, então cada dia de trabalho futuro gera um turno e o colaborador vê a mesma versão.
- Dado um mês com edições manuais ou trocas, quando publico, então elas são substituídas de hoje em diante e ficam no histórico.
- Dado um erro durante a gravação, então ciclo, turnos e trocas continuam na versão anterior.

### US2 — Retificar e republicar (P1)

Como gestor, quero corrigir um mês publicado sem mudar a visão da equipe antes da nova publicação.

- Dado um ciclo retificado, quando edito, então o colaborador continua vendo a última versão publicada.
- Quando republico, então a nova versão vale de hoje em diante e os dias passados não mudam.

### US3 — Saber o que será perdido (P2)

Como gestor, quero ver quantas edições e trocas serão desfeitas antes de confirmar.

- Dado que a escala mudou depois da prévia, quando confirmo, então recebo um conflito e uma nova prévia.

## Regras de origem

| ID | Regra | Fonte | Estado |
| --- | --- | --- | --- |
| RN-PLAN-184-01 | Publicar uma versão sobrescreve a escala diária do mês | PROV-001 | Aprovada |
| RN-PLAN-184-02 | Só hoje e dias futuros são sobrescritos | PROV-002, PROV-013 | Aprovada; turno de hoje já iniciado não muda |
| RN-PLAN-184-03 | Edições manuais são perdidas e trocas aprovadas são desfeitas | PROV-001 | Aprovada |
| RN-PLAN-184-04 | A substituição alcança só pessoas do ciclo ou da versão anterior dele | PROV-006 | Aprovada no H1 |

### Aceite comum às regras

| Campo | Definição |
| --- | --- |
| Pré-condições | Ciclo em rascunho, validação ou retificado; alertas críticos com ciência; horários definidos |
| Atores autorizados | Quem gere escalas e tem acesso a todas as pessoas afetadas |
| Tenant | Empresa do ciclo, obtida do usuário autenticado; cada funcionário conferido contra ela |
| Happy path | Publicar troca os turnos e devolve versão e contagens |
| Bordas e invariantes | Um turno ativo por pessoa e dia; virada de mês; mudança do limite legal em 2027-12-16; feriado; pessoa inativa; pessoa removida na retificação |
| Erros de domínio | Conflito de versão, pessoa em outro ciclo publicado no mesmo dia, regra de jornada violada |
| Efeitos colaterais | Turnos, trocas, cópia da versão e auditoria na mesma transação; aviso só após commit |
| Concorrência e idempotência | Repetir a mesma versão não tem efeito; edição, troca ou geração simultânea resulta em estado coerente ou conflito |
| Observabilidade | Contagens, duração e correlação, sem dados pessoais nem motivo de ausência |
| Testes | SC-001 a SC-005 |

## Requisitos

| ID | O sistema deve... | Regra | História |
| --- | --- | --- | --- |
| FR-001 | Gravar a escala diária e o status do ciclo juntos, ou nada | 01 | US1 |
| FR-002 | Limitar a substituição a hoje em diante, no fuso do ciclo, e às pessoas alcançadas | 02, 04 | US1, US2 |
| FR-003 | Cancelar os turnos substituídos, preservar o histórico e não os exibir nem contar como escala vigente | 01 | US1 |
| FR-004 | Cancelar, com motivo, trocas pendentes ou aprovadas cujo turno original ou de compensação foi substituído. Troca com um dia já cumprido é mantida e informada (PROV-015) | 03 | US1 |
| FR-005 | Mostrar antes da confirmação o que será criado, cancelado e desfeito, sem bloquear | 03 | US3 |
| FR-006 | Tratar a repetição da mesma versão como operação sem efeito | 01 | US1 |
| FR-007 | Permitir publicar um ciclo retificado e guardar cada versão publicada | 01 | US2 |
| FR-008 | Não gerar turno para folga, descanso, férias, atestado e falta. Treinamento e curso também não geram turno, mas aparecem para o colaborador (PROV-012) | 01 | US1 |
| FR-009 | Ter hora de início e fim para cada dia de trabalho. Origem: horário padrão do ciclo, com ajuste por dia (PROV-011) | 01 | US1 |
| FR-010 | Aplicar ao ciclo as mesmas regras de jornada da escala diária, com limite semanal e repousos vigentes na data do turno (PROV-016). Intervalo descontado (PROV-014, PROV-017) e semana de transição conforme PROV-018. Exceções legais dependem de revisão trabalhista | 01 | US1 |
| FR-011 | Recusar a geração automática em mês com ciclo publicado | 01 | US1 |
| FR-012 | Recusar a mesma pessoa no mesmo dia em dois ciclos publicados | 04 | US1 |
| FR-013 | Exigir acesso do ator a todas as pessoas afetadas e registrar auditoria | 01 | US1 |
| FR-014 | Manter a escala diária ao arquivar um ciclo | 01 | US2 |

## Critérios de sucesso

| ID | Critério | Origem |
| --- | --- | --- |
| SC-001 | Após publicar, os turnos vigentes de hoje em diante são exatamente os do ciclo, para gestor e colaborador | FR-001 a FR-003 |
| SC-002 | Nenhum turno de dia passado muda ao republicar | FR-002 |
| SC-003 | Falha induzida em qualquer etapa mantém a versão anterior completa | FR-001 |
| SC-004 | Publicar duas vezes a mesma versão deixa turnos, trocas e auditoria iguais aos de uma única publicação | FR-006 |
| SC-005 | Com duas empresas, publicar em uma não lê nem altera dados da outra | FR-013 |

## Escopo e exclusões

Fora do escopo: ponto, folha, envio de avisos (#175), novas legendas e migração automática de meses já publicados. Esses meses só mudam se o gestor retificar e republicar.

## Definition of Ready

- [x] Dossiê confirmado e perguntas PROV-011 a PROV-015 resolvidas.
- [x] Problema, ator, valor e aceite descritos.
- [x] Regras e casos de borda aprovados por completo.
- [x] Contrato REST revisado no H1.
- [x] Dependências, riscos e pendências explícitos.
- [x] Destino de encerramento: entrega oficial.
