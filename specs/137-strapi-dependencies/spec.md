# #137 — Dependências do CMS

Origem no [dossiê](interview.md) e na #99. O mantenedor precisa de um painel editorial funcional e de evidência de SCA para o PR #135.

## US1 — Atualização compatível
| Regra | Requisito | Critério de sucesso |
|---|---|---|
| RN-137-001, P01/P03 | FR-001 Alinhar Strapi, cloud e users-permissions em 5.67.0 com Node 22 sem downgrade forçado | SC-001 Instalação limpa reproduzível, árvore consistente, build e testes de identidade/editorial com banco descartável |
| RN-137-002, P01/P02 | FR-002 Confrontar o lockfile com as seis famílias reportadas e preservar o gate SCA | SC-002 Evidência por família e CI sem High/Critical não aceitos. Pendência mantém bloqueio |
| RN-137-003, P01/P04 | FR-003 Preservar a #136 e contratos do CMS | SC-003 Nenhum arquivo do checkout original alterado, sem supressões nem mudança de autorização |

## Limites e DoR
Mudança de dependências do CMS global. Sem alteração de schema planejada, contrato BFF/REST, tenant, identidade de usuários finais ou geração de escalas. Strapi permanece editorial. Falhas de testes e alertas relevantes pendentes impedem integração. Divergências de peer também bloqueiam, salvo a exceção temporária [R01](#r01) aprovada em P09. A aprovação de release continua separada.

## US2 — Navegação do painel (P05)
RN-137-004 → FR-004. Usar React Router DOM 7.18.8 sem alterar o Strapi 5.67.0. SC-004 exige uma única resolução do Router, inicialização em develop e produção, navegação e recarga no painel com dados sintéticos. Documentar o peer divergente e manter SC-002 obrigatório.

## US3 — Compatibilidade de sessão (P06)
RN-137-005 → FR-005. O CMS deve usar Zod 4.6.7 também na validação das opções de koa-session, sem desabilitar a validação, alterar cookies, identidade ou contratos. SC-005 exige instalação limpa reproduzível, falha explícita com fonte incompatível, entradas CommonJS e ESM funcionais, testes de configuração e integração, build, painel e SCA. Sem nova supressão.

## US4 — Dependências transitivas do CMS (P08)

- RN-137-006 → FR-006 — Resolver os alertas restantes de T007 sem override global de glob nem troca da versão do Strapi. Preservar seletores CSS, busca de arquivos, comunicação do React Query e navegação administrativa.
- SC-006 — Instalação limpa e árvore válida com Node 22, testes do CMS e build aprovados. Verificar consumidores com dados sintéticos e painel em desenvolvimento e produção local. Confirmar ausência dos alertas de T007 no npm audit e Trivy, sem novas exclusões.

## R01

**RN-137-004 · FR-004 · SC-004** — [Decisão P09](interview.md) de 21/12/2026. Wemerson assume o acompanhamento da divergência entre o peer `^6.30.3` declarado pelo Strapi 5.67.0 e o React Router DOM 7.18.8. A exceção vale exclusivamente para essa combinação no CMS com destino a `develop`. Não autoriza merge, promoção a `main`, deploy ou aceite dos demais riscos.

- Revisar até **20/01/2027**, ou antes se sair nova versão do Strapi ou ocorrer regressão. Mudanças de versão exigem nova avaliação. Sem renovação automática.
- Manter obrigatórios os testes administrativos, a integração com PostgreSQL descartável, as três imagens Docker e a CI completa, inclusive SC-002. Não suprimir avisos do fornecedor ou resultados da SCA.
- Em regressão, suspender a integração e seguir o [rollback por PR](plan.md#rollback-do-pr-141). Repetir os gates AppSec antes de avançar.
