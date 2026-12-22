# Inventário redigido · #128 · 22/12/2026

Evidência de T004–T006. Nenhum valor de credencial aparece aqui. Os SHAs citados já são públicos no GitHub.

## Método

- Clone independente em diretório temporário, sem shallow, buscando `main` e `develop` do GitHub (`main@3687977`, `develop@9ad72d9`).
- Gitleaks `v8.24.2@sha256:b5918eb9…`, a mesma imagem por digest do workflow. Execução com `--network none`, `--cap-drop ALL`, repositório montado somente leitura, `.gitleaks.toml` e `.gitleaksignore` da `develop`, `--ignore-gitleaks-allow` e `--redact=100`. Relatório JSON mantido só no diretório temporário local.
- Varredura separada da ancestralidade completa de cada ref (`--log-opts=<ref>`).

| Ref | Saída | Resultado |
| --- | --- | --- |
| `develop@9ad72d9` | 0 | Sem findings não excepcionados |
| `main@3687977` | 42 | **18 findings** em 9 commits |

## SC-01 · Ocorrências em main

| Arquivo | Regra | Qtd. | Commit | Tratamento já aplicado na develop (08/10) |
| --- | --- | ---: | --- | --- |
| `Backend/cms-strapi/.env.local` | generic-api-key | 6 | 47c27c1 | Arquivo retirado do histórico |
| `Backend/java-app1/demo/.env` | generic-api-key | 1 | c6798d2 | Arquivo retirado do histórico |
| `docker-compose.yml` | generic-api-key | 2 | cd66193, 4622b36 | Substituição literal |
| `Backend/cms-strapi/Docker/docker-compose.yml` | generic-api-key | 1 | 8446b64 | Substituição literal |
| `Backend/cms-strapi/config/database.ts` | generic-api-key | 1 | 8446b64 | Substituição; fallback removido do código |
| `Data/postgres/init.sql` | generic-api-key | 2 | 816a292 | Substituição literal |
| `Dados/postgres/init.sql` | generic-api-key | 2 | 2bc23ee | Substituição literal |
| `Backend/java-app1/demo/src/test/resources/application-test.yml` | generic-api-key | 1 | c6798d2 | Fixture JWT sintética, exceção exata por fingerprint |
| `Frontend/web-app3/escala/playwright.config.ts` | escala-secret-assignment | 1 | 4cb0f89 | Fixture sintética, exceção exata |
| `scripts/security/test-secret-scanner.sh` | slack-bot-token | 1 | 82e2a31 | Fixture sintética do harness, exceção exata |

Leitura: são as **mesmas 16 origens** tratadas na limpeza da `develop` (15 removidas + 1 fixture JWT), mais **2 fixtures sintéticas** posteriores. As três fixtures só aparecem como findings em `main` porque as exceções do `.gitleaksignore` usam os fingerprints dos SHAs reescritos da `develop`. Restam **15 ocorrências com valores reais** em `main`, que não são presumidamente válidas nem correspondem automaticamente aos 18 itens do inventário da [#143](https://github.com/DesignArtWorks/FullStack/issues/143).

> **Exposição atual.** O repositório é **público**. Esses 15 valores continuam legíveis no histórico de `main` e das refs listadas abaixo desde antes de 08/10/2026. Saneamento de histórico não revoga nada: a mitigação efetiva é a rotação ou revogação da #143. Recomenda-se priorizar a #143 pelos arquivos acima.

## SC-02 · Trabalho exclusivo de main

- `git merge-base origin/main origin/develop` não encontra ancestral comum (332 commits só em `develop`, 229 só em `main`).
- `main@3687977` é o merge do PR #112. Sua árvore é idêntica à do segundo pai, `de7ec5e` (merge do PR #111).
- O correspondente reescrito de `de7ec5e` na `develop` é `90053a2`, ancestral da `develop` atual. A comparação de árvores `90053a2` × `main` difere em **um único arquivo**: `Backend/cms-strapi/config/database.ts`, justamente o fallback de senha removido no saneamento.
- Mapeando por data de autoria e assunto, **todos os 229 commits de `main` têm correspondente na `develop`**, exceto o próprio merge #112, que não acrescenta conteúdo.

Conclusão: `main` **não contém trabalho ausente da `develop`**. Substituir `main` pela `develop` não perde conteúdo (RN-MAIN-002).

## SC-04 · Outras refs contaminadas

De 82 branches remotas, **58 alcançam pelo menos um dos 9 commits** acima, incluindo `main`. Não há tags. Não há PRs abertos. Branches limpas (24): `develop`, `master` e branches criadas após 08/10 (`security/issue-1xx-*`, `docs/issue-106-*`, `docs/issue-144-*`, `fix/issue-149-*`, `test/issue-149-*`, entre outras).

Branches contaminadas, fora do escopo autorizado da #128 e listadas para decisão de aposentadoria:

`42-p0-06platform-corrigir-strapi-duplicado-e-alinhar-docker-compose-ao-spring-boot-e-cms-strapi`, `alterschema`, `chore/issue-47-*` (3), `chore/issue-49-sync-main-into-develop`, `chore/issue-66-sync-main-into-develop`, `chore/reconcile-main-develop`, `copilot/*` (5), `docs/issue-50/51/90/93/96/114/116/120/122-*` (9), `feature/*` (25), `fix/frontend-inconsistencies`, `main`, `security/issue-107-ci-docker-socket-hardening` e demais listadas no relatório local. A lista completa é regenerável com o procedimento acima.

Também continuam alcançáveis: refs internas de PR (`refs/pull/*`), caches e visualizações do GitHub, e clones existentes. A remoção dessas cópias exige GitHub Support e coordenação de colaboradores, conforme o [plano da #106](../106-secret-scanner-pilot/history-remediation-plan.md#reintrodução-caches-e-recuperação).

## Observação

A ref `master` tem um único commit isolado (`093d4ef`, 20/10/2025, “configurado strapi”), sem relação com `develop`. É limpa, mas obsoleta; decidir junto com a aposentadoria das refs.
