# Ensaio da alternativa D · #128 · 22/12/2026

Autorização: H1 de Wemerson (“Aprovo a D”) para ensaio isolado e autorização explícita para criar um repositório público de teste (“Yes, create it”). Público porque o plano Free só aplica proteção de branch em repositórios públicos.

Repositório: [`wemersonnino/escala-main-rehearsal`](https://github.com/wemersonnino/escala-main-rehearsal), **descartável e só com conteúdo sintético**. Nenhum arquivo, histórico ou valor do Escala foi enviado. O segredo fictício é uma atribuição sintética de `JWT_SECRET` com valor inventado, usada apenas para acionar a regra `escala-secret-assignment`.

## Montagem

- `main` antiga com 3 commits, um deles com o segredo fictício (removido no commit seguinte, mas presente no histórico).
- `develop` com história **sem ancestral comum**, como no Escala.
- Workflow `Monorepo CI` com o job `CI / Required Gate`.
- Proteção clássica de `main` igual à do Escala lida em 22/12: PR obrigatório (0 aprovações, dismiss stale), `CI / Required Gate` estrito, resolução de conversas, aplicada a administradores, sem force push e sem deleção.

Linha de base: scanner da CI (Gitleaks 8.24.2 por digest, `.gitleaks.toml` do Escala) com saída **42** em `main` e **0** em `develop`. Force push de `develop` sobre `main` **recusado** (GH006).

## Execução e observações

| Passo | Resultado observado |
| --- | --- |
| 1. Renomear `main` → `archive/main-pre-saneamento` (API `branches/{b}/rename`) | **A regra de proteção acompanha o rename** (o padrão passa a ser o novo nome) e **a branch padrão também**. Requisições para `branches/main` passam a **redirecionar** para o arquivo. |
| 2. Criar a regra de proteção com padrão `main` antes de existir a ref (GraphQL `createBranchProtectionRule`) | Aceito. Regra idêntica à original. |
| 3. Criar `refs/heads/main` no SHA da `develop` (API `git/refs`) | Aceito sem bypass e sem force push. A ref **nasce protegida**, com todas as opções conferidas. |
| 4. Definir `main` como branch padrão | Aceito. |
| 5. CI no push de criação | `CI / Required Gate` **success** no SHA da nova `main`. |
| 6. Push direto e force push na nova `main` | Ambos **recusados** (GH006). |
| 7. Scanner em clone novo | Nova `main` saída **0**; arquivo saída **42**. Árvore da nova `main` idêntica à da `develop`. |
| 8. Fluxo regular de PR `develop` → `main` | PR comparável, `MERGEABLE`/`CLEAN`, checks verdes e merge concluído. A promoção volta a ser um PR comum. |
| 9. Aposentar o arquivo | Exige remover a regra de proteção do arquivo e depois apagar a ref. Ambos aceitos. |
| 10. Commit contaminado após apagar o arquivo | **Continua acessível por SHA** pela API do GitHub. Confirma a necessidade de GitHub Support para caches e objetos. |

## Consequências para a execução real

1. Ordem segura: **rename → criar regra `main` → criar ref `main` → trocar a branch padrão → conferir CI e proteção**. Entre o rename e a criação da ref, não existe `main`, e a padrão é o arquivo. Não há janela com `main` desprotegida.
2. O rename move a proteção para o arquivo. O arquivo continua protegido até decisão explícita de aposentadoria, e qualquer exclusão exige remover essa regra antes. Isso é uma mudança de proteção em uma ref que está sendo aposentada, e deve constar da decisão da #144.
3. O redirecionamento de `main` após o rename pode afetar integrações e clones durante a janela. A janela deve ser curta, sem merges em andamento, e o redirecionamento termina quando a nova `main` é criada (observado no ensaio: após o passo 3, `branches/main` respondeu com a nova ref).
4. Em um repositório **público**, o arquivo `archive/main-pre-saneamento` continua expondo os 15 valores reais enquanto existir. Recomenda-se não mantê-lo público: guardar um bundle privado offline, apagar a ref e pedir ao GitHub Support a limpeza de objetos, caches e `refs/pull/*`.
5. As 57 outras branches contaminadas continuam expondo os mesmos valores. Sem a rotação da #143, a promoção sozinha não reduz a exposição.

## Limites do ensaio

Repositório pessoal, não de organização. Sem ruleset ativo, sem integrações externas e sem PRs fechados antigos contra `main`. O efeito em `refs/pull/*` históricos e em integrações deve ser conferido novamente na execução real. O repositório de teste deve ser apagado depois do review (o token atual não tem o escopo `delete_repo`).
