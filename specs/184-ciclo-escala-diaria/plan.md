# Plano — ciclo mensal e escala diária

Spec: `184-ciclo-escala-diaria` | Issue: #184 | Branch da documentação: `claude/project-thread-8ult1l`
Base: `develop` em `2cb6388` | Constituição 2.0.0 | Data: 2026-12-28

## Gate e modo de execução

Dossiê: [interview.md](interview.md). Gate: PENDING. Execução por fases.

| Parada humana | O que revisar | Estado |
| --- | --- | --- |
| H1, antes de alterar código | Esta spec, contratos, migration e respostas PROV-011 a PROV-015 | PENDING; Wemerson |
| H2, após o MVP (US1) | Publicação demonstrada, diff e testes reais | PENDING; Wemerson |
| H3, decisão fora da spec | Lacuna encontrada durante a execução | Bloqueia o trecho afetado |

## Desenho técnico proposto

1. **Dados.** Migration aditiva: origem, versão do ciclo e publicação que cancelou o turno em `work_shifts`, com o mesmo vínculo de cancelamento e o status anterior nas trocas e nos turnos; início e fim nas atribuições; tabela com a cópia de cada versão publicada; restrição única de ciclo, pessoa e dia nas atribuições. Conferir duplicatas antes de criar a restrição.
2. **Caso de uso.** Um serviço de domínio puro recebe ciclo, turnos atuais, trocas e data atual e devolve o que criar e cancelar. A persistência fica em adapter, seguindo o padrão de `core/scheduling`.
3. **Transação.** Publicação, turnos, trocas, cópia e auditoria no mesmo commit do PostgreSQL. Cancelar antes de inserir, com flush entre os passos, para respeitar o índice único de turno ativo.
4. **Concorrência.** Bloqueio por empresa e mês, compartilhado com a geração e mantido até o fim da transação. `@Version` e índice único são a garantia final; Redis não substitui o banco (CON-05).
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
| CON-03 | Empresa vem do usuário autenticado; escopo por pessoa; testes com duas empresas | PENDING de testes |
| CON-04 | Um turno ativo por pessoa e dia; capacidade e jornada validadas | PENDING: PROV-014, PROV-016 e T002 |
| CON-05 | Soft delete, versões, Flyway e auditoria | PENDING de migration revisada |
| CON-06 | Contrato e OpenAPI descritos; aviso após commit | PENDING de H1 |
| CON-07 | Prévia, conflito, erro e sucesso na tela existente | PENDING de H1 |
| CON-08 | IDs ligados às tarefas | PASS documental |
| CON-09 | PR para develop; branch definida pelo ambiente da sessão, fora do padrão `<tipo>/issue-<n>` | PENDING de aceite do desvio |

## Riscos

| Risco | Mitigação |
| --- | --- |
| Pessoa segue uma troca desfeita | Prévia para o gestor e aviso com #175. Avaliar no H1 se o aviso é condição para liberar |
| Gatilho de capacidade falha ao cancelar turno de quem tem setor | Corrigir antes (T002) e testar com o gatilho ligado |
| Cancelar turno a turno esbarra na capacidade mínima durante a troca do mês | Validar o resultado final, não cada passo; decidir o mecanismo no H1 |
| Publicar em lote escalas acima do limite legal atual | Atualizar antes os parâmetros de jornada, com vigência por data e revisão trabalhista (T004) |
| Perda de dados por defeito | Voltar ao estado anterior à publicação, a partir dos turnos e trocas que ela cancelou |

## Recuperação

Desligar a sincronização por configuração devolve a publicação ao comportamento atual. A migration é aditiva e pode permanecer. Após uma publicação com defeito, a restauração volta ao estado anterior a ela, de hoje em diante e em operação auditada: cancela os turnos que ela criou e reativa os turnos e as trocas que ela cancelou. Reaplicar a versão defeituosa não é recuperação. Por isso, cada cancelamento registra a publicação que o causou e o status anterior, que é o restaurado, inclusive na primeira publicação, quando não há versão anterior do ciclo.

Só a publicação mais recente pode ser desfeita. Se um dia mudou depois dela, por edição ou troca decidida, a recuperação é recusada com a lista desses dias e nada muda até uma pessoa resolvê-los. Trocas ainda abertas sobre turnos da publicação desfeita são canceladas com motivo. Tudo ocorre em uma transação, sob o mesmo bloqueio por empresa e mês.
