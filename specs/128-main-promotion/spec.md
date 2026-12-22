# [#128](https://github.com/DesignArtWorks/FullStack/issues/128) · Saneamento de main e promoção segura de develop

US1 · Como mantenedor do Escala, quero que `main` passe a refletir a `develop` aprovada sem carregar histórico com segredos e sem contornar proteções, para que a promoção e o gate da [#99](https://github.com/DesignArtWorks/FullStack/issues/99) tenham uma base auditável.

Fontes: corpo da #128 (decisões PROV-MAIN001–012 de Wemerson, 09/10/2026), [plano de limpeza da #106](../106-secret-scanner-pilot/history-remediation-plan.md), [minuta da #144](../144-emenda-con09/emenda.md) e pedido de Wemerson em 22/12/2026: “Start both” (planejamento local da #128 e governança da #144). Este recorte é **somente planejamento e inventário**. Não autoriza operação remota sobre `main`, proteções ou outras refs.

## Requisitos

- FR-01 / RN-MAIN-001 / SC-01. Inventário redigido das ocorrências do scanner em `main` e `develop`, por arquivo, regra e commit, sem valores. Classificar por evidência e relacionar com o tratamento já aplicado na `develop` em 08/10.
- FR-02 / RN-MAIN-002 / SC-02. Provar se `main` contém trabalho ausente da `develop`, comparando árvores e mapeando commits.
- FR-03 / RN-MAIN-003/004 / SC-03. Comparar alternativas de promoção, com efeito no scanner, nas proteções, na constituição (CON-09) e no rollback. Recomendar uma e listar as decisões humanas necessárias.
- FR-04 / RN-MAIN-005 / SC-04. Inventariar as outras refs que continuariam alcançando commits contaminados, sem incluí-las automaticamente na limpeza.
- FR-05 / SC-05. Registrar dependências bloqueantes (#143, #144, #106) e o efeito na #99, sem fechar issues por inferência.

## Critérios de sucesso

- SC-01. Scanner com a configuração e a imagem por digest da CI, sem rede, com `--redact=100`. Saída 0 em `develop` e contagem reproduzível em `main`. Nenhum valor no repositório, na issue ou no Slack.
- SC-02. Comparação de árvores identifica todo arquivo divergente e todo commit de `main` sem correspondente na `develop`.
- SC-03. Cada alternativa declara se passa no AC-MAIN001 (histórico sem findings não excepcionados) e se exige suspender proteção ou force push.
- SC-04. Lista de refs contaminadas com contagem total.
- SC-05. Nenhuma alteração em `main`, proteções, tags ou outras branches. Diff exclusivamente documental.

## Fora do escopo

Rotação ou revogação de credenciais (#143), ratificação da emenda (#144), execução do saneamento, limpeza de caches do GitHub, deploy. Mudança de runtime, contratos REST, tenant ou banco: nenhuma.
