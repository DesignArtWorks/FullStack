# Plano da #144

[Entrevista](interview.md) e [especificação](spec.md). H1 limitado ao pedido de 22/12 para preparar e publicar a proposta em Draft. H2 após a minuta, com revisão humana do texto e dos impactos antes de avançar. A decisão normativa exige aprovações próprias.

## Contexto, estrutura e validação

Base origin/develop em 80a0d4c, branch docs/issue-144-emenda-con09 em worktree exclusiva. A [constituição](../../.specify/memory/constitution.md) e o [fluxo do projeto](../../AGENTS.md) exigem integração completa. A decisão de terminar o piloto em develop delimita a execução e mantém a lacuna.

Alterar apenas interview.md, spec.md, plan.md, tasks.md e emenda.md nesta pasta. Verificar links, escopo, casos de decisão, rastreabilidade e diff. Sem mudança de backend, frontend, CMS, UX, dados, autorização, contratos ou infraestrutura. Testes de runtime, build e health local não se aplicam ao diff documental. CI obrigatória continua aplicável.

## Constitution Check inicial

| ID | Resultado | Evidência ou limite |
| --- | --- | --- |
| CON-01 | N/A | Sem alteração de fontes de verdade |
| CON-02 | N/A | Sem código ou dependências |
| CON-03 | N/A | Sem operação de identidade ou tenant |
| CON-04 | PASS | Decisão de negócio restrita ao Draft, PROV-004 |
| CON-05 | PASS | Só metadados de evidências, sem credenciais |
| CON-06 | N/A | Sem contrato REST, BFF ou comunicação de produto |
| CON-07 | PASS | Escopo de publicação explícito em SC-03 |
| CON-08 | PENDING | Codex valida artefatos e registra SHA antes do PR |
| CON-09 | PENDING | Base e isolamento conferidos. PR e checks futuros, ratificação com responsáveis. FAIL da #106 permanece. |

## Rastreabilidade

[Ledger](tasks.md). O corpo do PR registra o SHA da versão submetida e os checks do head ficam no GitHub. Sem aprovação ou com falha, manter Draft e bloqueios.

## Constitution Check final antes do PR · 22/12/2026

| ID | Resultado | Conferência do diff |
| --- | --- | --- |
| CON-01 | N/A | Cinco documentos sem fluxo operacional |
| CON-02 | N/A | Nenhuma dependência ou módulo alterado |
| CON-03 | N/A | Sem endpoints, identidade ou acesso a tenant |
| CON-04 | PASS | Critérios de decisão explícitos na matriz, sem vigência |
| CON-05 | PASS | Cronologia preservada, sem valores privados |
| CON-06 | N/A | Sem produtor ou consumidor novo |
| CON-07 | PASS | Minuta distingue entrega, promoção e produção |
| CON-08 | PASS | T001–T003, 29 referências locais válidas e diff limpo. Revisão manual das condições de bloqueio e da ausência de efeito retroativo. |
| CON-09 | PENDING | Base e escopo confirmados. T004 e checks no GitHub, revisão e T005 com Wemerson e responsáveis. Sem conformidade integral declarada. |

A revisão verificou que CI isolada não fecha issue, emenda sem decisão específica não fecha a #106 e inventário pendente impede o gate final da #99. A validação é documental e não executa essas regras automaticamente.
