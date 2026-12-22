# Proposta de emenda ao CON-09 · #144

**Aprovada por Wemerson em 22/12/2026; vigente a partir da integração do PR de ratificação em `develop`.** Até essa integração, a versão 1.0.0 continua obrigatória. Versão **2.0.0** porque permitir o encerramento técnico antes da promoção relaxa uma obrigação. Registro da aprovação em [tasks.md](tasks.md). A disposição específica sobre o incidente de 08/10 (condição 4) continua pendente.

## Por que decidir

Em 08/10/2026, na limpeza de develop e da branch do PR #124, a exigência de PR foi suspensa e houve force push. A restrição ao ator autorizado não persistiu. Isso abriu uma janela para alterações por terceiros, sem evidência aqui de que tenham ocorrido. Faltou registrar o check constitucional da publicação antes dos PRs #124 e #125. A autorização pontual e a revisão posterior preservam a classificação **CON-09 histórico FAIL**.

A [revisão de 21/12](../106-secret-scanner-pilot/tasks.md) registrou em develop PR obrigatório, atualização da branch, conversas resolvidas e CI / Required Gate. Bypass inclusive administrativo, force push e exclusão estavam desabilitados. A exigência de aprovações formais estava desmarcada. Secret Protection e Push Protection estavam ativas. A configuração da branch não substitui aprovação de uma emenda.

As integrações regulares do [PR #142](https://github.com/DesignArtWorks/FullStack/pull/142) em 2b0c01a ([CI](https://github.com/DesignArtWorks/FullStack/actions/runs/50896288559)) e do [PR #145](https://github.com/DesignArtWorks/FullStack/pull/145) em 80a0d4c ([CI](https://github.com/DesignArtWorks/FullStack/actions/runs/50901281142)) comprovam entrega técnica posterior. Nenhuma altera o resultado de outubro.

## Redação proposta para CON-09

Substituir somente o item iniciado por “Tarefa só é concluída” e ampliar a evidência exigida. Os demais itens e princípios permanecem integrais.

> Tarefa só é concluída com critério e evidência. PR aberto não significa entregue. Por padrão, a issue só fecha após validações, integrações e publicação das referências Git exigidas, com inventário final, riscos e rollback.
>
> Uma issue de implementação PODE encerrar seu escopo técnico em develop somente quando **todas** as condições seguintes forem satisfeitas.
>
> 1. A especificação identifica esse destino e os responsáveis de Produto, Arquitetura e Segurança aprovam explicitamente a delimitação e suas dependências. A aprovação identifica escopo, data e evidências. A regra não se aplica ao próprio gate de produção, à promoção nem à remediação com bloqueador técnico em aberto.
> 2. Todos os critérios do escopo técnico passam. Há PR protegido integrado em develop, SHA revisado, checks obrigatórios do head, SHA de integração, testes, inventário, riscos e rollback. Nenhum requisito técnico pendente pode ser renomeado como operacional para obter aceite.
> 3. Cada obrigação posterior tem issue vinculada à origem e ao gate de publicação, responsável, prazo ou marco, critérios verificáveis e efeito bloqueante registrado. O gate consolida essas obrigações independentemente do estado da issue de origem. Uma referência ausente, inválida ou sem evidência mantém o bloqueio. Um requisito de segurança não pode ser removido por esta via.
> 4. Havendo falha histórica, preservar o resultado original e exigir decisão específica, rastreável e aprovada pelas três áreas sobre impacto, correções, prevenção e bloqueios remanescentes. Nenhuma falha em curso pode ser dispensada. Um caso anterior exige reavaliação expressa após a entrada em vigor.
>
> O registro de fechamento DEVE dizer “aceite técnico em develop, produção pendente” e apontar para o gate e a promoção. O aceite técnico NÃO autoriza release, deploy, bypass ou redução de controles. A promoção continua exigindo PR de develop para main com as proteções e validações aplicáveis. A produção exige cumprimento integral dos critérios de segurança e operação, verificados novamente para a versão candidata.
>
> **Evidência adicional exigida:** quando houver separação, registrar no ledger e nas issues relacionadas a decisão identificada, os vínculos, os bloqueios ativos e o estado de cada marco. Se uma evidência perder validade, suspender a entrega afetada, reabrir o acompanhamento correspondente e revalidar antes de prosseguir.

## Decisão específica pendente para o Escala

| Caso | Resultado verificável |
| --- | --- |
| Proposta recusada, incompleta ou sem vigência | Aplicar 1.0.0. Sem encerramento da #106 ou #99, sem liberação de main. |
| Emenda aprovada, sem disposição explícita sobre o incidente | [#106](https://github.com/DesignArtWorks/FullStack/issues/106) continua aberta. A votação geral não resolve a [#144](https://github.com/DesignArtWorks/FullStack/issues/144). |
| Emenda vigente, incidente deliberado e todos os critérios técnicos comprovados | Reavaliar o aceite da #106 individualmente. Registrar efeito na #106, #99 e #128. Nenhum encerramento automático. |
| [#143](https://github.com/DesignArtWorks/FullStack/issues/143) com 18 referências pendentes | Manter o marco #103/#106/#109 sob coordenação de Wemerson antes do gate final da #99. Exigir evidências sanitizadas por item. O verificador offline não comprova revogação. |
| [#128](https://github.com/DesignArtWorks/FullStack/issues/128) sem reconciliação segura | Manter a promoção pendente. As 18 ocorrências históricas relatadas em main não têm correspondência presumida com os 18 itens da #143. |
| Segredo real confirmado | Relatar sem valores, abrir filha de remediação e bloquear a entrega afetada até correção. Trabalhos independentes podem continuar. |

A [#99](https://github.com/DesignArtWorks/FullStack/issues/99) preserva **todos** os P0, P1, testes, revisões e critérios de saída, inclusive a validação operacional da [#109](https://github.com/DesignArtWorks/FullStack/issues/109). A tabela não substitui esse inventário. O gate deve consultar as evidências das dependências mesmo que a issue técnica tenha sido fechada.

## Disposição do incidente de 08/10

Decisão de Wemerson em 22/12/2026, como Produto, Arquitetura e Segurança: **manter o FAIL com prevenção**.

| Elemento | Disposição |
| --- | --- |
| Resultado | **CON-09 histórico FAIL preservado.** Não há dispensa retroativa, e a restauração das proteções não converte o resultado. |
| Impacto | Durante a janela de 08/10, a exigência de PR foi suspensa, houve force push e a restrição ao ator autorizado não persistiu. Não há evidência registrada de alteração por terceiros. |
| Correções já feitas | Proteções de `develop` restauradas e conferidas em 21/12/2026: PR obrigatório, branch atualizada, `CI / Required Gate`, conversas resolvidas, sem bypass, force push ou exclusão. Secret Protection e Push Protection ativas. |
| Prevenção adotada | Operações sobre refs protegidas seguem o procedimento validado no ensaio da #128 ([Draft #155](https://github.com/DesignArtWorks/FullStack/pull/155), `specs/128-main-promotion/rehearsal.md`): nenhuma suspensão de proteção e nenhum force push; regra de proteção criada antes de qualquer ref nova; conferência registrada das proteções antes e depois da operação; interrupção imediata se ator, regra ou evidência divergirem. Isso complementa os passos desta seção abaixo. |
| Bloqueios remanescentes | Rotação ou revogação da [#143](https://github.com/DesignArtWorks/FullStack/issues/143). Autorização própria para as operações administrativas da alternativa D da [#128](https://github.com/DesignArtWorks/FullStack/issues/128). Gate da [#99](https://github.com/DesignArtWorks/FullStack/issues/99). |
| Efeito na #106 | Reavaliação individual do aceite **após a entrada em vigor** da 2.0.0, exigindo as quatro condições do CON-09, incluindo a #143 vinculada ao gate. Sem encerramento automático. |

## Prevenção e recuperação

1. Antes do PR, o executor registra base, head, CON-01 a CON-09, escopo, atores e regras efetivas. Segurança confere restrições e proteções com evidência datada, sem material sensível. Revalidar antes da integração.
2. Se o ator, a regra ou a evidência divergir, interromper a operação. O mantenedor restaura as proteções pelo procedimento autorizado e confirma o estado efetivo. Segurança revisa eventos e referências da janela. Registrar impacto e remediação na issue vinculada.
3. Retomar somente após nova verificação, revisão humana e checks pelo fluxo protegido. Corrigir ou reverter por PR sem reintroduzir conteúdo exposto. A proposta não cria autorização para reescrita ou suspensão de proteção.

## Alternativas, impacto e vigência

Manter 1.0.0 e registrar apenas o progresso em develop mantém uma única condição de fechamento e prolonga o acompanhamento técnico. Separar marcos melhora a visibilidade do trabalho entregue, mas pode ocultar pendências se o relatório considerar só issues fechadas. Por isso, a proposta exige vínculos e verificação no gate. Uma dispensa retroativa apagaria a falha e é descartada.

Antes de ratificar, sincronizar no PR de emenda e revisar o diff final dos seguintes artefatos. Esta minuta ainda não altera as regras ativas.

| Artefato | Alteração necessária ou conclusão de impacto |
| --- | --- |
| [Constituição](../../.specify/memory/constitution.md) | Aplicar a redação, versão, data efetiva, responsáveis e histórico de aprovação. |
| [AGENTS](../../AGENTS.md) e [guia](../../docs/desenvolvimento-orientado-especificacao.md) | Alinhar passos 8 e 9 e etapa 7 do guia. Preservar Definition of Done e fluxo de promoção. |
| [Entrevista](../../.specify/templates/interview-template.md), [spec](../../.specify/templates/spec-template.md), [plano](../../.specify/templates/plan-template.md) e [tarefas](../../.specify/templates/tasks-template.md) | Perguntar destino, registrar decisão e vínculos, avaliar CON-09 nos dois checks e separar aceite, promoção e produção no ledger. |
| [Skill de entrega](../../.agents/skills/escala-issue-delivery/SKILL.md) e specs abertas | Conciliar instruções de fechamento e revisar cada escopo, começando pela [#106](../106-secret-scanner-pilot/plan.md). Preservar snapshots históricos. |
| [ADR-005](../../docs/adr-005-secrets-producao-aws.md), [ADR-007](../../docs/adr-007-exposicao-servicos-producao.md), [AppSec](../../docs/appsec-criterios-de-aceite.md) e [CI](../../docs/ci-gates.md) | Sem relaxamento de política de segredos, exposição, testes ou controles. Nenhuma alteração de runtime ou automação. |

Wemerson coordena a submissão. Produto, Arquitetura e Segurança devem registrar individualmente decisão, data, SHA revisado e justificativa, incluindo o efeito no caso histórico. **Todas pendentes.** Sem sincronização, revisão e ratificação explícita, manter 1.0.0. Para abandonar a proposta, encerrar o Draft sem integrar. Após eventual vigência, uma reversão exige novo PR de governança, revisão das issues afetadas e preservação das evidências.
