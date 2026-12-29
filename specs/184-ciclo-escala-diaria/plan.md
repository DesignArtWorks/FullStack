# Plano — ciclo mensal e escala diária

Spec: `184-ciclo-escala-diaria` | Issue: #184 | Branch: `claude/project-thread-8ult1l`
Base: `develop` em `64235ef` | Constituição 2.0.0 | Data: 2026-12-28

## Gate e modo de execução

Dossiê: [interview.md](interview.md). Gate: APPROVED no H1. Execução por fases.

| Parada humana | O que revisar | Estado |
| --- | --- | --- |
| H1, antes de alterar código | Esta spec, contratos, migration e respostas PROV-011 a PROV-015 | APPROVED; Wemerson, 2026-12-28 |
| H2, após o MVP (US1) | Publicação demonstrada, diff e testes reais | PENDING; Wemerson |
| H3, decisão fora da spec | Lacuna encontrada durante a execução | Bloqueia o trecho afetado |

## Desenho técnico proposto

1. **Dados.** Migration aditiva: origem, versão do ciclo e publicação que cancelou o turno em `work_shifts`, com o mesmo vínculo de cancelamento e o status anterior nas trocas e nos turnos; início e fim nas atribuições; tabela com a cópia de cada versão publicada; restrição única de ciclo, pessoa e dia nas atribuições. Conferir duplicatas antes de criar a restrição. Vincular a troca ao turno de compensação que ela gera. Remover `uk_work_shift_employee_date` da entidade `WorkShift` e, se existir, do banco: ela inclui cancelados e impediria a substituição em bancos criados com `ddl-auto: update`. Fica o índice parcial `uq_work_shifts_active_employee_day`.
2. **Caso de uso.** Um serviço de domínio puro recebe ciclo, turnos atuais, trocas e data atual e devolve o que criar e cancelar. A persistência fica em adapter, seguindo o padrão de `core/scheduling`.
3. **Transação.** Publicação, turnos, trocas, cópia e auditoria no mesmo commit do PostgreSQL. Cancelar antes de inserir, com flush entre os passos, para respeitar o índice único de turno ativo.
4. **Concorrência.** Bloqueio por empresa e mês, compartilhado com a geração. Reaproveitar o `DistributedLockService` da #173, que já mantém o bloqueio até o fim da transação, hoje com chaves separadas para ciclo e geração. `@Version` e índice único são a garantia final; Redis não substitui o banco (CON-05).
5. **Contrato.** Nova prévia `GET /api/v1/scheduling/cycles/{id}/publication-preview`. `POST .../publish` recebe a referência da prévia e devolve contagens; divergência retorna 409. Rota BFF e `OpenApiController` acompanham.
6. **Leitura.** As consultas do dia, do mês e do painel desconsideram turnos substituídos.

Sem mensageria, dependência ou serviço AWS novos. Para 200 pessoas, são cerca de 6 mil linhas por mês, gravadas em lote.

### Alternativas avaliadas

| Opção | Resultado |
| --- | --- |
| Conciliar e preservar trocas e edições | Recomendada na análise, não escolhida (Q001) |
| Só preencher dias vazios | Rejeitada: retificação não chega ao colaborador |
| Ler direto do ciclo | Rejeitada: exige refazer trocas e edições |

## Constitution Check

| Princípio | Avaliação antes das tarefas | Resultado |
| --- | --- | --- |
| CON-01 | Spring é dono da regra; UI passa pelo BFF | PASS no desenho |
| CON-02 | Decisão em domínio puro, com portas e adapters; dívida dos serviços atuais registrada | PASS no desenho |
| CON-03 | Empresa vem do usuário autenticado; escopo por pessoa; testes com duas empresas | PASS: testes com duas empresas e gestor sem alcance |
| CON-04 | Um turno ativo por pessoa e dia; capacidade e jornada validadas | PASS no MVP; exceções legais pendentes de revisão trabalhista |
| CON-05 | Soft delete, versões, Flyway e auditoria | PASS no MVP; migration em revisão no H2 |
| CON-06 | Contrato e OpenAPI descritos; aviso após commit | PASS para publicar; prévia na T014 |
| CON-07 | Prévia, conflito, erro e sucesso na tela existente | PARTIAL: confirmação, erro e sucesso prontos; prévia e conflito na T014 |
| CON-08 | IDs ligados às tarefas | PASS documental |
| CON-09 | PR para develop; branch definida pelo ambiente da sessão, fora do padrão `<tipo>/issue-<n>` | PENDING de aceite do desvio |

## Riscos

| Risco | Mitigação |
| --- | --- |
| Pessoa segue uma troca desfeita | Prévia para o gestor e aviso com #175. Avaliar no H1 se o aviso é condição para liberar |
| Gatilho de capacidade falha ao cancelar turno de quem tem setor | Corrigir antes (T002) e testar com o gatilho ligado |
| Cancelar turno a turno esbarra na capacidade mínima durante a troca do mês | Validar o resultado final, não cada passo; feito com gatilho adiado para o fim da transação |
| Publicar em lote escalas acima do limite legal atual | Atualizar antes os parâmetros de jornada, com vigência por data e revisão trabalhista (T004) |
| Perda de dados por defeito | Voltar ao estado anterior à publicação, a partir dos turnos e trocas que ela cancelou |

## Recuperação

Desligar a sincronização por configuração (`SCHEDULE_CYCLE_SHIFT_SYNC_ENABLED=false`) devolve a publicação ao comportamento atual. A migration é aditiva e pode permanecer.

Desfazer uma publicação com defeito é uma operação auditada, em uma transação e sob o bloqueio de empresa e mês. Reaplicar a versão defeituosa não é recuperação.

1. **Condição única.** Só pode ser desfeita a publicação vigente de um ciclo ainda `PUBLICADO` e sem nenhuma mudança posterior, de hoje em diante, nas pessoas e nos dias que ela alcançou, mesmo nos dias que deixou vazios. Isso inclui turno novo ou editado, presença, falta e troca aberta ou decidida. Também é recusada se uma troca a restaurar envolver um dia já passado. Em qualquer outro caso, nada é desfeito, os motivos são listados e a correção segue por retificação e nova publicação.
2. **Dias passados.** Não mudam (RN-PLAN-184-02) e são listados para correção manual.
3. **Turnos e trocas, só de hoje em diante.** Os turnos criados por ela são cancelados. Os turnos e trocas que ela cancelou voltam ao status anterior, guardado no cancelamento.
4. **Ciclo.** Volta a rascunho na primeira publicação ou a retificado quando há versão anterior, que passa a ser a vigente. A cópia defeituosa fica no histórico, marcada como desfeita. O número da próxima versão é sempre maior que o de todas as cópias guardadas, inclusive as desfeitas.
