# Ledger #128

[Spec](spec.md) · [Plano](plan.md) · [Inventário](inventory.md)

| Tarefa | Origem | Estado e prova |
| --- | --- | --- |
| T001 | Setup | **Feito.** Branch `security/issue-128-main-promotion-plan` a partir de `develop@9ad72d9`. Worktrees, bancos e `.env` preservados. |
| T002 | Setup | **Feito.** spec, plan, tasks e inventário. Decisões reutilizadas do corpo da #128. |
| T003 | Setup | **Feito.** #99 aberta; #103 e #147/#149 fechadas; #106, #109, #143 e #144 abertas. Proteção de `main` lida pela API em 22/12/2026. Sincronizar ref não equivale a liberar release ou deploy. |
| T004 | FR-01 / SC-01 | **Feito.** `develop` saída 0; `main` saída 42 com 18 findings em 9 commits, 15 com valores reais e 3 fixtures sintéticas. Repositório público. |
| T005 | FR-02, FR-04 / SC-02, SC-04 | **Feito.** `main` sem trabalho exclusivo; diferença de árvore só em `config/database.ts`. 58 de 82 branches contaminadas; nenhuma tag; nenhum PR aberto. |
| T006 | FR-03 / SC-03 | **Feito.** Alternativas A–D; recomendada D (aposentar e recriar `main`). |
| T007 | H1 / H3 | **H1 aprovado** em 22/12/2026: Wemerson respondeu “Aprovo a D” à pergunta “Aprova a alternativa D (aposentar e recriar a main) como método para o ensaio?”. O escopo liberado é só o ensaio isolado. H3 (#144) continua PENDING, e a execução em `main` segue bloqueada. |
| T008 | US1 | **Feito.** Ensaio de D em repositório público descartável, só sintético. Ver [rehearsal.md](rehearsal.md). |
| T009 | US1 / SC-02, SC-03 | **Feito no ensaio.** Nova `main` nasce protegida, CI verde, push direto e force push recusados, scanner 0 e árvore igual à `develop`; PR `develop` → `main` volta a funcionar. **H2 aprovado** por Wemerson em 22/12/2026 (“Aprovo o H2”), em resposta a “Aprova o resultado do ensaio (H2)?”. |
| T010–T013 | US1 / Polish | **BLOCKED** pela #144 (H3) e pela #143. |
