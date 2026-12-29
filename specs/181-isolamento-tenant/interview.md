# Dossiê — #181 Isolamento entre empresas

Interlocutor: Wemerson. Data: 28/12/2026. Estado: decisões registradas a partir da conversa; não houve entrevista por fases.

| ID | Afirmação | Classe | Fonte |
| --- | --- | --- | --- |
| PROV-001 | Uma consulta sem `companyId` não pode cruzar empresas, com prova em PostgreSQL real | [DECISÃO] | tarefa iniciada por Wemerson |
| PROV-002 | O banco ainda é de desenvolvimento e pode ser alterado | [FATO] | mensagem de Wemerson |
| PROV-003 | Escopo: filtro, empresa em turnos e trocas, e RLS com usuário de banco separado | [DECISÃO] | cartão respondido por Wemerson |
| PROV-004 | A empresa do turno é a do funcionário na criação | [PRESSUPOSTO] | proposta apresentada; nenhum fluxo muda funcionário de empresa. Confirmar em H2 |
| PROV-005 | Ausências e ciências recebem a mesma proteção | [PRESSUPOSTO] | mesma lacuna; confirmar em H2 |

H2 aprovado por Wemerson em 28/12/2026 ("já revisei pode enviar"), com PROV-004 e PROV-005 descritos na revisão. O merge continua sendo decisão humana.

PROV-006 [DECISÃO] Wemerson solicitou atualizar o PR #203 com develop após #201 e corrigir o conflito do DataInitializer, versões Flyway e compatibilidade RLS. Reaplicam-se H1 e H2 no escopo da atualização solicitada. Sem merge do PR, promoção ou mudança na #136. PROV-007 [EVIDÊNCIA] Em PostgreSQL 17 descartável, a consulta do guard da #188 retornou falso sem escopo para uma conta demonstrativa existente e verdadeiro em escopo de sistema.
