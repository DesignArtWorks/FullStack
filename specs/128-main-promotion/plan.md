# Plano — saneamento de main e promoção de develop

Spec: `128-main-promotion` | Issue: #128 | Branch: `security/issue-128-main-promotion-plan`
Base: `develop@9ad72d9` | Constituição 1.0.0 (minuta 2.0.0 da #144 sem vigência) | Data: 22/12/2026

## Gate socrático e modo de execução

Decisões reutilizadas do corpo da #128 (PROV-MAIN001–012). Pedido de 22/12/2026: iniciar o planejamento local da #128 e a governança da #144 (“Start both”). Gate: método **D aprovado para ensaio** em 22/12/2026 (PROV-MAIN012 resolvida para o ensaio; execução em `main` ainda depende da #144).

| Parada humana | Artefato | Estado |
| --- | --- | --- |
| H1 — escolha do método | Este plano, [inventário](inventory.md) e alternativas abaixo | **Aprovado (D)** · Wemerson, 22/12/2026, somente para ensaio |
| H2 — após ensaio isolado | [rehearsal.md](rehearsal.md): ensaio de D, scanner e proteções | **Aprovado** · Wemerson, 22/12/2026. Não libera a execução em `main` |
| H3 — governança | Decisão da #144 sobre operações excepcionais e o FAIL de CON-09 | PENDING · Wemerson (Produto, Arquitetura, Segurança) |

Commit, push ou PR deste plano não autorizam nenhuma operação remota sobre `main`.

## Technical Context

| Campo | Estado observado |
| --- | --- |
| Refs | `main@3687977` e `develop@9ad72d9`, sem merge base |
| Proteção de `main` | Proteção clássica: PR obrigatório (0 aprovações), `CI / Required Gate` estrito, resolução de conversas, aplicada a administradores, force push e deleção proibidos. Ruleset `wemerson` ativo sem branches incluídas |
| Visibilidade | Repositório público, 0 forks, 0 PRs abertos |
| Scanner | Gitleaks 8.24.2 por digest; `develop` PASS, `main` 18 findings ([inventário](inventory.md)) |
| Runtime | Nenhuma alteração. Diff só em `specs/128-main-promotion/` |

## Alternativas de promoção

O GitHub não abre PR entre históricos sem ancestral comum, e qualquer caminho que mantenha os commits atuais de `main` na ancestralidade falha no AC-MAIN001.

| # | Alternativa | AC-MAIN001 (histórico limpo) | Exige suspender proteção de `main` ou force push? | Avaliação |
| --- | --- | --- | --- | --- |
| A | PR com `merge --allow-unrelated-histories` de `develop` sobre `main` | **Falha**: os 9 commits contaminados continuam ancestrais | Não | Descartada (RN-MAIN-003) |
| B | Rebase de `develop` sobre `main` | **Falha**: mesma razão, e reescreve `develop` | Sim, na `develop` | Descartada (RN-MAIN-003) |
| C | Janela de manutenção: atualizar `main` para o SHA da `develop` com force push e lease | Passa | **Sim**: força push em `main` com proteção relaxada, o mesmo padrão do incidente de 08/10 | Viável só após decisão da #144 |
| D | **Aposentar e recriar `main`**: criar a regra de proteção para `main` já idêntica à atual; renomear a `main` atual para `archive/main-pre-saneamento`; definir a nova `main` a partir do SHA aprovado da `develop`; validar CI; decidir depois a exclusão do arquivo | Passa | **Não há force push em `main`**. Há criação de ref e troca da branch padrão, que também são operações administrativas | **Recomendada**, sujeita a ensaio e à #144 |

### Por que D

- A nova `main` nasce do histórico já saneado e escaneado da `develop`, que passa no scanner sem exceções novas.
- Nenhum commit é reescrito e não há troca de ponteiro com force push. O inventário prova que nada se perde (SC-02).
- A `main` antiga fica preservada sob outro nome até decisão explícita, o que serve de rollback sem reexpor nada além do que já está público.
- Mesmo assim, renomear a branch padrão e mexer em proteções são operações administrativas fora do fluxo PR. Por isso D também depende de H3, e não deve ser executada antes da decisão da #144.

### Pontos validados no ensaio de D (ver [rehearsal.md](rehearsal.md))

1. Em repositório de ensaio, confirmar como o GitHub trata a proteção clássica ao renomear a branch padrão (se a regra acompanha o novo nome) e garantir que a nova `main` nunca fique sem proteção.
2. Confirmar que criar a ref `main` com proteção já ativa é aceito sem bypass e que `CI / Required Gate` roda no push de criação.
3. Conferir efeitos em PRs fechados contra `main`, em workflows com `branches: [main]` e em integrações externas.
4. Repetir o scanner na nova `main` com a política estrita da entrega.

## Ordem e dependências

1. **#143 · rotação ou revogação** — prioritária pela exposição pública dos 15 valores reais. Só Wemerson pode executar. Não depende da escolha do método.
2. **#144 · governança** — decidir a minuta 2.0.0 e o tratamento de operações excepcionais (C ou D) e do FAIL histórico.
3. **#106** — encerrar quando 1 e 2 estiverem comprovados.
4. **#128** — H1 (método) → ensaio isolado (H2) → execução na janela aprovada → CI pós-operação → registro na #99.
5. **Refs contaminadas** — 57 além de `main`: aposentar ou excluir por decisão explícita; solicitar ao GitHub Support a limpeza de `refs/pull/*` e caches.

## Constitution Check

| Princípio | Aplicação | Resultado |
| --- | --- | --- |
| CON-01 a CON-08 | Recorte documental, sem runtime, tenant, REST, dados ou dependências | N/A justificado |
| CON-09 | Nenhuma issue fechada nem promoção nesta fase; PR documental para `develop` | PASS para este recorte. Execução de C ou D: PENDING (#144) |

## Validação e rollback deste recorte

- Validação: `git diff --check`, links relativos, ausência de valores (busca pelos padrões do scanner no diff) e checks obrigatórios do PR.
- Rollback: reverter o commit documental. Nenhum dado, ref ou proteção foi alterado.
