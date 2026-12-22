# #144 · Aceite técnico e publicação

[Entrevista](interview.md) · [Plano](plan.md) · [Tarefas](tasks.md) · [Texto para revisão](emenda.md)

## US1 · P1

Como responsável pela entrega do Escala, quero identificar o que foi integrado e o que ainda impede publicar. Uma issue encerrada sem vínculo com o trabalho restante pode ocultar um bloqueador da [#99](https://github.com/DesignArtWorks/FullStack/issues/99).

| Requisito e origem | Regra | Critério verificável |
| --- | --- | --- |
| FR-01 · PROV-001/003 | RN-01 · Separar os marcos somente com decisão explícita | SC-01 · PR aberto, CI verde isolada ou pendência técnica não permitem aceite. Sem decisão registrada aplica-se o fluxo integral. |
| FR-02 · PROV-002/004 | RN-02 · Preservar FAIL e controles da #99 | SC-02 · Distinguir o incidente de #142/#145, indicar prevenção, recuperação e responsáveis. Nenhum cenário libera produção por aceite técnico. |
| FR-03 · PROV-003/004 | RN-03 · Proposta sem vigência | SC-03 · Mostrar versão, impactos, responsáveis e rollback. Draft separado para develop. Sem mudar a constituição vigente, fechar issues ou promover main. |

## Limites

O recorte permite apenas documentação de governança. A [#143](https://github.com/DesignArtWorks/FullStack/issues/143) continua responsável pelas evidências de rotação. A [#128](https://github.com/DesignArtWorks/FullStack/issues/128) continua responsável pelo tratamento de main. Sem autenticação, material privado, operação de infraestrutura, alteração de contratos ou efeitos por tenant.
