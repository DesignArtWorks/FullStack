# Dossiê da entrevista — ciclo mensal e escala diária

Spec/issue: 184 | Interlocutor: Wemerson | Entrevistador: Claude
Data: 2026-12-28 | Estado: CONFIRMADO no H1
Escopo autorizado: implementação do MVP (US1), com parada no H2.

Este dossiê registra só respostas reais. Q001 e Q002 vieram de cartões de múltipla escolha. Q003 é a resposta de Wemerson ao pedido de aprovação das cinco propostas do PR #187.

## 1. As três canônicas

| Canônica | Resposta | Origem | Estado |
| --- | --- | --- | --- |
| O que estamos construindo | Publicar o ciclo grava os turnos na escala diária, sobrescrevendo o mês de hoje em diante | Q001, Q002 | Decidido |
| Para quem | Gestor que publica e colaborador que consulta a escala | Issue #184 | Confirmado no H1 |
| Critério de sucesso | Gestor e colaborador veem a mesma versão publicada (SC-001 a SC-005) | Issue #184 e proposta | Confirmado no H1 |

Validação humana do entendimento: confirmada em 2026-12-28 (Q003).
Destino de encerramento: entrega oficial (padrão).

## 2. Registro de proveniência

| Pergunta | Resposta real | Origem |
| --- | --- | --- |
| Q001 / Como publicar o ciclo atualiza a escala diária? Opções: conciliar (recomendada), sobrescrever, preencher dias vazios, ler direto do ciclo | "Sobrescrever o mês" | Wemerson, 2026-12-28 |
| Q002 / Republicar no meio do mês sobrescreve também os dias passados? Opções: só de hoje em diante (recomendada), mês inteiro | "Não, só de hoje em diante" | Wemerson, 2026-12-28 |
| Q003 / Aprovar as cinco propostas do PR #187, o que libera a implementação do ciclo mensal? | "sim para todas as perguntas" | Wemerson, 2026-12-28 |

O texto de Q001 informava que cada publicação apaga edições manuais e desfaz trocas aprovadas.

| ID | Afirmação | Classe | Fonte | Afeta |
| --- | --- | --- | --- | --- |
| PROV-001 | Publicar sobrescreve a escala diária do mês | [DECISÃO] | Q001 | RN-PLAN-184-01, 03 |
| PROV-002 | Dias passados não são sobrescritos | [DECISÃO] | Q002 | RN-PLAN-184-02 |
| PROV-003 | Publicar hoje só muda o status do ciclo | [FATO] | `ScheduleCyclePublicationService` em `2cb6388` | FR-001 |
| PROV-004 | O ciclo não guarda hora de início e fim, exigidas por `work_shifts` | [FATO] | `ScheduleCycleAssignment`, `WorkShift` | FR-009 |
| PROV-005 | Ciclo retificado não pode ser publicado de novo | [FATO] | `ScheduleCyclePublicationService.publish` | FR-007 |
| PROV-006 | Só são substituídos turnos de pessoas do ciclo ou da versão anterior dele | [PRESSUPOSTO] | Proposta, protege outras unidades | RN-PLAN-184-04 |
| PROV-007 | Turnos substituídos são cancelados, não apagados | [RESTRIÇÃO] | CON-05 e chave estrangeira das trocas | FR-003 |
| PROV-008 | Trocas pendentes ou aprovadas cujo turno original ou de compensação foi substituído são canceladas com motivo | [PRESSUPOSTO] | Proposta, decorre de PROV-001 | FR-004 |
| PROV-009 | O aviso de perdas não bloqueia a publicação | [PRESSUPOSTO] | Proposta | FR-005 |
| PROV-010 | O gatilho de capacidade mínima converte o setor (UUID) para BIGINT e falha em UPDATE | [EVIDÊNCIA] | Reproduzido em PostgreSQL 16 temporário com migrations e SQL de `2cb6388` | T002 |
| PROV-016 | A EC 141/2026 limita a semana normal a 42 h desde 2026-12-16 e a 40 h a partir de 2027-12-16, com dois repousos semanais. O código usa 44 h e aceita seis dias seguidos | [EVIDÊNCIA] | Resumos do texto: [JurisNauta](https://jurisnauta.com/vade-mecum/emendas-constitucionais/emenda-constitucional-141-de-16-de-outubro-de-2026) e [CNI](https://conexaotrabalho.portaldaindustria.com.br/media/publication/files/RT%20Informa%20-%20N.%2046%20Novembro%20-%20Emenda%20Constitucional%20no%20141%202026%20altera%20a%20duracao...pdf), lidos em 2026-12-28. Texto oficial não conferido; exige revisão trabalhista | FR-010 |
| PROV-017 | O intervalo é presumido: 1 h acima de 6 h, quando não informado. A escala não registra o intervalo real | [PRESSUPOSTO] | Decorre de PROV-014 | FR-010 |
| PROV-018 | A semana que cruza a mudança de limite compara o total da semana com o limite vigente em cada turno dela | [PRESSUPOSTO] | Decorre de PROV-014 | FR-010 |
| PROV-019 | As páginas renderizadas no servidor não recebiam dados, porque enviavam só Bearer, que o BFF recusa desde a #55 | [EVIDÊNCIA] | Reproduzido na aplicação em 64235ef | US1 |

Categorias examinadas: implicações Q001 e Q002; perspectivas alternativas Q001. As demais seguem pendentes.

## 3. Termos quantificados

| Termo | Definição | Estado |
| --- | --- | --- |
| "Hoje em diante" | Data atual no fuso do ciclo, com hoje incluído | Turno de hoje já iniciado não é substituído (PROV-013) |

## 4. Riscos e perspectivas

| Cenário | Implicação | Encaminhamento |
| --- | --- | --- |
| Colaborador segue uma troca desfeita | Falta ou presença no dia errado | Aviso após confirmação, coordenado com #175 |
| Gestor perde edições sem perceber | Retrabalho e conflito com a equipe | FR-005 e histórico |
| Conciliar em vez de sobrescrever | Preservaria trocas e edições | Avaliada e não escolhida em Q001 |

## 5. Perguntas respondidas no H1

Todas aceitas como propostas em Q003. As exceções da EC 141/2026 seguem dependentes de revisão trabalhista.

| ID | Pergunta e proposta aceita | Dono | Requisito |
| --- | --- | --- | --- |
| PROV-011 | O horário vem de um padrão do ciclo com ajuste por dia (proposta) ou de cada pessoa? | Wemerson | FR-009 |
| PROV-012 | Treinamento e curso, que valem zero hora, geram turno? Proposta: não, só exibir | Wemerson | FR-008 |
| PROV-013 | Turno de hoje já iniciado é substituído? Proposta: não | Wemerson | RN-PLAN-184-02 |
| PROV-014 | O intervalo é descontado e o limite semanal segue a data do turno (42 h, depois 40 h), com dois repousos? Hoje 5 dias de 08:00 às 17:00 somam 45 h e são recusados pelo limite de 44 h. Exceções da EC 141/2026 (negociação coletiva, contratos públicos, alta remuneração, regimes diferenciados) dependem de revisão trabalhista | Wemerson | FR-010 |
| PROV-015 | Troca entre um dia passado e um futuro: o que acontece ao substituir o dia futuro? Proposta: cancelar a troca só se nenhum dos dias foi cumprido; caso contrário, mostrar no aviso | Wemerson | FR-004 |

Resultado do gate pré-implementação: APPROVED por Wemerson em 2026-12-28.
H2: "Aprovar e seguir", resposta de Wemerson ao cartão "Aprovar o H2 e seguir com as próximas fases do ciclo mensal?", em 2026-12-28.
Próximo passo: revisão das fases 3 e 4 no PR.
