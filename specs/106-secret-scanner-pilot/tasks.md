# Tarefas — #106 por fases

> **Revisão de 21/12/2026.** Ver [T016](tasks.md#t016) e o [contrato offline](contracts/local-validation.md). Os registros de fases anteriores preservam as decisões da época.

Spec: 106-secret-scanner-pilot | Issue: #106 | [Plano](plan.md) | [Dossiê](interview.md) | [Controles](controls.md)
Base: 0efcc18f0dc3a8cc53974de363d3f6128ea73cac | Branch: security/issue-106-secret-scanner-pilot
Fase autorizada: US1, H1 aprovado por Wemerson em 2026-10-08. H2/US2/limpeza PENDING.

## Setup

- [x] **T001 — Investigar quadro, fontes e base.** FR-001/009. Dep.: nenhuma. Arquivos: workflow/scripts/docs/AGENTS. Prova: quadro autenticado Ready #103/#106/#109, In progress #99; fetch e worktree base 0efcc18. Aceite: piloto executável escolhido, trabalho local de UI preservado.
- [x] **T002 — Conduzir e fechar entrevista real.** FR-001 a FR-010. Dep.: T001. Arquivo: interview.md. Prova: 27 respostas reais, Q027 “sim” ao fechamento; fontes/abertas e refinamentos registrados. Aceite: dossiê concluído, sem converter fechamento em H1/entrevista plenamente validada.
- [x] **T003 — Consolidar/verificar documentos para H1.** FR-008/009. Dep.: T002. Arquivos: os cinco desta pasta. Prova: PowerShell confirmou links locais, cinco seções e checks CON inicial/final; git diff --check e scanner versionado aprovados em 2026-10-08. Aceite: proposta e pendências concretas para Wemerson; nenhum script/workflow alterado.

Checkpoint C1: dossiê e desenho revisáveis; gate implementação PENDING.

**H1 — revisão humana antes de código existente:** Wemerson revisa spec/plan/controls, arquivos, riscos e testes US1. Estado APPROVED US1 em 2026-10-08. Aprovar US1 não libera US2, rewrite de histórico, autenticação externa, promoção main ou fechamento #99. Aprovação pode registrar recorte específico e condição existente sem pedir confirmação idêntica novamente.

## Foundational — somente após H1 US1

- [x] **T004 — Verificar scanner, refs e inventariar exceções.** RN-SEC106-001/002; FR-001/002/004. Dep.: T003/H1. Arquivos: research.md, .gitleaks*, relatório redigido. Prova: documentação oficial e inventário sem valores. Aceite: versão/digest/status/cobertura estabelecidos; ocorrências reais não classificadas como fictícias por conveniência.
- [x] **T005 — Preparar controles e observar falha pertinente.** RN-SEC106-001/002; FR-001/003. Dep.: T004. Arquivo: test-secret-scanner.sh. Prova: harness em repo sintético, incluindo segredo só no passado/refs e erro de execução. Aceite: falha distingue cobertura ausente/detecção esperada, sem ser erro de ambiente ou teste artificial.

Checkpoint C2: testes/refs prontos; findings do histórico real podem impedir integração, sem bloquear teste isolado independente. H3 para alteração de política/exceção.

## US1 (P1), MVP

- [x] **T006 [US1] — Integrar scanner histórico ao job.** RN-SEC106-001/002; FR-001 a FR-004. Dep.: T005/H1. Arquivos: workflow, scan-secret-history.sh se necessário, controles. Prova: harness, refs/SHA, scan redigido e execução CI. Aceite: develop/head PR cobertos, erro não vira PASS, exceção específica, nenhum request externo de validade.
- [x] **T007 [US1] — Demonstrar MVP e conciliar docs.** FR-008/009; SC-001 a SC-004/008/009. Dep.: T006. Arquivos: docs/secret-scanning-issue-106.md, docs/ci-gates.md, ledger. Prova: diff, harness/CI e docs coerentes com execução. Aceite: resultados reais e limitações, sem afirmar scanner limpo se findings permanecem.

Checkpoint C3: US1 demonstrável; integração ainda sujeita a finding/CI/revisão.

**H2 — após MVP:** Wemerson revisa resultado, diff, provas, riscos/pendências e PR se aberto. Estado PENDING. Testes verdes não substituem aceite. Não iniciar US2/rewrite/merge por silêncio.

## US2 e remediação — recortes condicionais, após H2

- [x] **T008 — Preparar plano operacional de limpeza.** RN-SEC106-004; FR-005/007. Dep.: T004 e inventário. Arquivo: history-remediation-plan.md. Prova: refs/clones/backup privado/recovery/fingerprints, sem segredo. Aceite: AB-002 resolvida e autorização específica; preparar não é executar.
- [ ] **T009 — Resolver e desenhar contrato local.** RN-SEC106-003; FR-006. Dep.: H2, AB-001/003. Arquivo: contracts/local-validation.md. Prova: decisão humana e mapping por tipo/serviço/fontes. Aceite: estados/efeitos/limites/alvos e tratamento de signing keys definidos; H1 próprio antes da implementação.
- [ ] **T010 [US2] — Testar e implementar diagnóstico local.** RN-SEC106-003; FR-006. Dep.: T009/H1 próprio. Arquivo: tooling/testes conforme contrato aprovado. Prova: sandbox de sucesso/negado/indisponível e acesso real local quando autorizado. Aceite: histórico e .env ignorados, zero autenticação externa/valores em log/efeito de negócio; resultado inconclusivo não é credencial inválida.
- [ ] **T011 — Aplicar remediação histórica/registrar rotação no marco.** RN-SEC106-004; FR-005/007. Dep.: T008 e autorização operacional específica. Prova: plano aprovado/ensaio/scan real redigido/ref SHA; rotação depois #103/#106/#109, antes gate final #99. Aceite: nenhuma reescrita/bypass implícito; rotação não marcada antes de executar.

T011 coordena o marco de rotação, não cria dependência circular para concluir #106. Findings reais que impeçam o próprio gate exigem resolução específica anterior; aceitação temporária de validade local não é aprovação de allowlist real.

**H3:** AB-001/002/003/004 ou nova decisão ausente bloqueia somente tarefa dependente. Voltar ao diálogo antes de editar/operar esse trecho.

## Polish / entrega

- [ ] **T012 — Verificar push protection e gates finais.** FR-009/010. Dep.: história/recortes concluídos, H2. Arquivos: evidências, plan/tasks. Prova: configuração disponível ou AB-004 explícita, CON final, todos os jobs CI aplicáveis. Aceite: nenhuma pendência crítica escondida, riscos/rollback e limitações registrados.
- [ ] **T013 — Commit/push/PR no destino autorizado.** FR-009. Dep.: gates do recorte. Prova: SHA/PR reais; corpo cita issue/spec/T IDs. Aceite: PR develop protegido com revisão/checks do head, sem bypass. PR de revisão pode existir antes de H2 sem autorizar merge.
- [ ] **T014 — Registrar integração e handoff para #99.** FR-007/009. Dep.: T013/checks/revisão/escopo. Prova: merge SHA/CI/revisor e inventário na issue/PR. Aceite: não promover main, fechar #99 ou alegar deploy por esta entrega; fechar #106 só quando integrações/aceites exigidos cumpridos.

## Ledger

| Tarefa | Estado | Prova real | Commit / PR / bloqueio |
| --- | --- | --- | --- |
| T001 | DONE | Quadro/issues/fontes consultadas, base fetch e worktree criado | Base 0efcc18; sem commit novo |
| T002 | DONE | Diálogo Q001–Q027 e fechamento humano | interview.md, aprovação H1 pendente |
| T003 | DONE | Cinco documentos e verificações locais aprovadas em 2026-10-08 | Sem commit/push/PR nesta preparação; H1 PENDING |
| T004–T014 | TODO | Não executadas | H1/H2/H3 e dependências acima |

## Aprovações humanas

| Checkpoint | Dono | Artefato | Decisão / estado | Escopo |
| --- | --- | --- | --- | --- |
| Fechamento | Wemerson | Recorte Q027 | “sim”, 2026-10-08 | Dossiê e preparação do plano |
| H1 US1 | Wemerson | spec/plan/controls/tasks desta versão | APPROVED, resposta sim, 2026-10-08 | Scripts/workflow US1 |
| H2 | Wemerson | MVP/diff/resultados efetivos | PENDING | Próxima fase/integração conforme recorte |
| H1 US2 / limpeza | Wemerson | Contrato/plano específicos ainda não produzidos | PENDING | Nenhuma execução autorizada |

## Validação desta preparação

| Verificação | Resultado | Evidência |
| --- | --- | --- |
| Links, cinco seções, IDs e tabelas CON | PASS preparação | PowerShell: cinco arquivos com links resolvidos; cinco seções no dossiê; duas ocorrências CON-01 a CON-09 no plan; revisão da matriz de IDs |
| Diff / scanner versionado dos documentos | PASS preparação | git diff --check sem erro; check-versioned-secrets.ps1: Versioned secret scan passed; cinco arquivos em git add -N para inspeção, sem commit |
| Runtime/testes/lint/build/Docker | N/A | Apenas cinco Markdown novos; implementação ainda não iniciada |
| Scanner histórico/autenticação/rewrite/CI novo | NÃO EXECUTADO | Nenhuma alegação de PASS/limpeza/revogação |

Tasks é snapshot até seu último commit; resultados posteriores de aprovação/CI/merge são registrados no PR/issue com fonte real e conciliados na próxima atualização pertinente.

## Execução US1 — 2026-10-08

H1 aprovado por Wemerson, resposta literal “sim”, somente US1. T004 DONE: imagem v8.24.2/digest validada; 20 exceções inventariadas, 18 locais retiradas e duas sintéticas preservadas. T005 DONE: RED com segredo removido em clone depth=1 (0 em vez de 42), antes do wrapper; GREEN nos controles de padrões/exceção e refs independentes. T006 implementado localmente, CI remoto PENDING. T007 demonstração local concluída; H2 PENDING.

Scan real de origin/develop e da branch piloto na base 0efcc18: BLOCKED por findings. Não é PASS do histórico, não prova validade e não houve login/rewrite. Remediação não autorizada pela US1. Resultados finais serão registrados no PR de revisão.

Sintaxe sh e dois harnesses: PASS. PowerShell rastreado e diff --check: PASS. Runtime/backend Docker health/OpenAPI e builds locais N/A: scripts/CI/documentação, nenhum código de aplicação alterado. Os oito jobs remotos continuam obrigatórios; não alegar aprovação global até execução do head.

As tabelas de preparação anteriores são snapshots; este registro posterior prevalece para H1/T004/T005. T008–T012/T014 continuam pendentes. T013 autorizado somente para commit/push/PR draft de revisão, sem merge.

### Evidência local final

Histórico completo das duas refs na base 0efcc18: **16 findings**, BLOCKED (status interno 42). Nenhum valor foi impresso. Os 18 fingerprints removidos não equivalem à contagem final: cobertura/ref e deduplicação do scanner determinam as ocorrências detectadas. Harness final após relatório temporário sanitizado: PASS. Links Markdown e scanner PowerShell: PASS. H2 PENDING; CI remoto pendente.

## Remediação após o MVP — 2026-10-08

Este registro posterior prevalece sobre os snapshots anteriores para o recorte de remediação.
Wemerson: “Então vamos tratar as ocorrências e o obter o CI verde”. H2 libera preparação/correção/ensaio de limpeza; US2, rotação, merge e alteração de proteção não foram aprovados por esse pedido.

| Tarefa | Estado atual | Evidência |
| --- | --- | --- |
| T006/T007 | DONE MVP; integração bloqueada | PR #124; run 37818305235: seis outros jobs PASS, scanner 16 findings/42, Required Gate FAIL consequente |
| T008 | DONE preparação; publicação depende H3 | history-remediation-plan.md: refs/SHA, clone independente, leases/atomic, proteção, recuperação, demais refs/clones |
| T011 | IN_PROGRESS | Ensaio isolado PASS: 15 ocorrências removidas; uma fixture JWT sintética proposta como exceção exata; scanner completo sem findings não excepcionados; nenhuma ref remota modificada neste snapshot |
| T009/T010 | PENDING US2 | Sem autenticação de valores encontrados ou rotação |
| T012/T014 | PENDING | CI remoto do head final, manutenção/revisão e integração ainda não concluídos |

CMS: fallback de DATABASE_PASSWORD removido para PostgreSQL/MySQL; testes RED com duas falhas pertinentes, depois GREEN (sete testes de segurança no total); build Docker Node 22 PASS. Nenhum contrato REST, regra de tenant ou código backend/frontend alterado. A fixture JWT foi identificada como frase de testes de 41 bytes, exclusiva de application-test.yml nas árvores originais e não reutilizada nos .env locais verificados. Nova exceção específica proposta para revisão humana; nenhuma exclusão ampla.

Harnesses de padrões/exceções e história/refs/erros PASS; scanner completo do candidato develop 43a8f12 e entrega c4c1f3f PASS (0). Revisão assistiva independente PASS sem regressão concreta; não substitui aceite humano. Mapa/evidência sanitizados retidos em armazenamento gerenciado de segurança. Valores privados não publicados.

A stack oficial foi parada durante a sessão (containers exited por volta de 18:29 UTC, backend 137/OOMKilled false). Resposta local de CMS não comprova runtime do container parado. Build/testes do CMS corrigido foram executados isoladamente; não atribuir à aplicação corrigida uma falha de host/serviço não identificado.

H3 publicação PENDING: develop requer PR, Required Gate atualizado e conversas resolvidas, protege administradores e proíbe force push. Aprovar explicitamente a exceção de manutenção descrita no plano antes de operar. Não remover checks obrigatórios nem fazer merge do PR com CI vermelho. Remediação de main/demais refs/forks/caches/clones permanece fora do escopo.

### Autorização excepcional — somente este caso

Wemerson confirmou “SIM. MAS PARA SOMENTE ESTE CASO” em 2026-10-08, após revisão do plano concreto: exceção sintética e manutenção de develop/branch PR #124 com force push restrito, suspensão temporária de exigência de PR e restauração imediata, mantendo checks obrigatórios. H3 APPROVED exclusivamente para essa operação; não é política permanente nem autorização para outros PRs, main, rotação ou merge com CI vermelho.

Base sanitizada publicada em security/issue-106-history-maintenance (43a8f12e4774eccfe28ef61623485d4ab0fa90ff) apenas para validação CI prévia. Desenvolver a operação requer Required Gate aprovado nessa base, scanner estrito PASS, SHAs remotos ainda iguais aos esperados e restauração verificada da proteção. Estado da troca de refs/CI final registrado em evidência externa depois da operação.

## Publicação excepcional executada — 2026-10-08

Registro posterior que prevalece sobre estados pendentes anteriores. Wemerson aprovou a exceção somente para este caso e confirmou a identidade no GitHub. Publicação atômica com leases exatos concluída: develop b83673be1c69ee1786f18cc922f1427b37d917db e branch do PR #124 9e098443ab2d1d4c17c3dde2fa740af9af824850. main e demais referências preexistentes não foram alteradas.

A execução manual da base passou, mas o servidor rejeitou a primeira troca: workflow_dispatch não satisfaz checks obrigatórios. Como não há ancestral comum com a develop antiga, um gatilho push restrito à branch temporária security/issue-106-history-maintenance foi acrescentado à base saneada. O run [37832667534](https://github.com/DesignArtWorks/FullStack/actions/runs/37832667534) passou nos oito jobs. A entrega remove esse gatilho temporário; Required Gate e scanner permanecem obrigatórios.

O scanner estrito local passou na ancestralidade completa dos dois SHAs publicados. O run real de PR [37833171774](https://github.com/DesignArtWorks/FullStack/actions/runs/37833171774) passou nos oito jobs, incluindo o scan de ambos os históricos e CI / Required Gate. Wemerson mesclou o PR #124 em 2026-10-08T19:39:11Z, commit 8b7a80a008b990ce6b9848a2d4e73b1d7d6dcf58. Os checks de qualquer entrega posterior exigem execução própria.

As proteções originais foram restauradas e comparadas: PR obrigatório, Required Gate de GitHub Actions, atualização de branch, resolução de conversas e aplicação a administradores; force push e deleções proibidos. Incidente da janela: a restrição ao ator selecionado não persistiu na interface; ao detectar, a regra inteira foi imediatamente restaurada. Não permanece permissão excepcional.

15 ocorrências históricas foram removidas; uma fixture JWT comprovadamente sintética foi aceita por fingerprint exato, somada às duas exceções sintéticas anteriores remapeadas. Nenhuma exclusão ampla de testes foi criada. O CMS deixou de ter fallback de senha PostgreSQL/MySQL e os sete testes de segurança/build passaram no CI real.

T011 está BLOCKED no aceite completo: limpeza das duas refs autorizadas concluída; rotação no marco ainda pendente. T013/T014 também estão BLOCKED no aceite global; registram os fatos de entrega/integração US1 por #124, sem declarar conformidade integral da governança ou conclusão de #106. CON-09 da manutenção é FAIL: suspensão temporária da exigência de PR/force push e registro pré-PR ausente não cumprem a constituição vigente, apesar da autorização humana específica. Proteções restauradas não alteram esse resultado histórico. US2, rotação e fechamento de #106/#99 permanecem pendentes. Histórico em main/outras branches/forks/caches e clones antigos permanece fora do escopo. Reaplicar trabalho antigo somente em clone/base saneada com novo scan; não mesclar o histórico antigo. Credenciais não foram rotacionadas neste desenvolvimento local.
## Conciliação após revisão de #125 — 2026-10-08

A revisão encontrou duas inconsistências documentais reais: T011 inclui rotação ainda não executada, e plan.md não tinha Constitution Check consolidado da publicação efetiva. Corrigidas neste recorte sem alterar a definição da tarefa, fabricar rotação ou datar um check posterior como prévio.

Este ledger é canônico para o estado atual das tarefas; tabelas anteriores são snapshots históricos e não devem alimentar automação de estado. Uma tarefa usa somente TODO, IN_PROGRESS, BLOCKED ou DONE; subentregas ficam na evidência. Checkboxes refletem este ledger. PASS/FAIL/PENDING são resultados de requisitos/checks, não estados de tarefa.

| Tarefa / gate | Estado efetivo | Evidência e limite |
| --- | --- | --- |
| T001 | DONE | Exploração/base/isolamento registrados no snapshot inicial |
| T002 | DONE | Entrevista Q001–Q027 e fechamento humano em interview.md |
| T003 | DONE | Spec/plan/controles preparados e aprovação H1 registrada |
| T004 | DONE | Imagem/digest, exceções específicas e controles verificados |
| T005 | DONE | RED/GREEN do histórico e cenários de refs/erro registrados |
| T006 | DONE | Integração US1 em #124; run 37833171774, oito jobs SUCCESS |
| T007 | DONE | MVP US1 demonstrado, revisado por Wemerson e integrado em #124 |
| T008 | DONE | history-remediation-plan.md e plano/ensaio aprovados somente neste caso |
| T009 | BLOCKED | Contrato US2/AB-001/003 e H2 próprio pendentes, Wemerson |
| T010 | BLOCKED | Depende de T009 e H1 próprio; diagnóstico/autenticação local não executados |
| T011 | BLOCKED | Limpeza concluída e scan completo PASS; rotação no marco original pendente, Wemerson |
| T012 | BLOCKED | CON-09 da manutenção FAIL e push protection específica não comprovada; decisão formal pendente, Wemerson |
| T013 | BLOCKED | Publicação US1 real #124/#125; aceite global depende de T012, sem conformidade integral |
| T014 | BLOCKED | Merge US1 real 8b7a80a e registro 0e9e58d; handoff final depende de T013/aceites; sem main/fechamento #106/#99 |

H2 US1: revisão e merge realizados por Wemerson em #124; não autoriza US2. H3 manutenção: aprovação excepcional já registrada, encerrada com proteção restaurada. A tabela pós-execução em plan.md discrimina CON-01–CON-09, fonte e pendência; não substitui um check pré-PR que não foi documentado no momento correto.

## Retomada de conclusão — 17/11/2026 (estado mais recente)

Pedido humano: concluir #106. Base develop f3426c2765777cf12450cc0c6909c3d3fa170647;
branch security/issue-106-completion, worktree isolado /tmp/escala-106-completion.
Instruções AGENTS anteriores foram revogadas pelo usuário nesta sessão; aceites
funcionais da issue e fatos históricos continuam preservados, sem inventar PASS.

| Tarefa | Estado | Evidência atual |
| --- | --- | --- |
| T001–T008 | DONE | Entregas históricas preservadas; controles US1 reexecutados com imagem fixada, PASS |
| T009 | DONE | AB-001 decidida: inconclusivo não libera segredo; contrato AB-003 apresentado e aprovado explicitamente; contracts/local-validation.md |
| T010 | IN_PROGRESS | Implementação e 14 testes sintéticos PASS; mapping/execução real local ainda pendentes, solicitados ao mantenedor |
| T011 | BLOCKED no aceite completo | Limpeza já entregue; rotação não executada, mantém marco após #103/#106/#109 e antes #99. Não transformar em requisito circular nem afirmar revogação |
| T012 | IN_PROGRESS | Secret Protection ativo e Push protection On observados na UI autenticada após autorização específica; controles históricos PASS; CI do novo head pendente. Incidente CON-09 antigo permanece FAIL histórico |
| T013 | IN_PROGRESS | Preparação do PR de diagnóstico, sem bypass; integração ainda pendente |
| T014 | BLOCKED | Aguardar evidências finais e revisão; #99/#128/main não encerrados por esta fatia |

Verificações locais: `python3 -m unittest discover -s scripts/security -p
'test_local_credentials.py' -v`: 14 testes PASS, 3,52 s; a primeira tentativa
falhou por restrição do sandbox a sockets, repetida autorizadamente em loopback.
`py_compile` e `git diff --check` PASS. Gitleaks dir dos scripts novos PASS.
Harnesses test-secret-scanner.sh/test-secret-history.sh PASS em Docker sem rede,
com digest vigente; erros impressos nos cenários negativos são esperados.
PowerShell não disponível localmente; gate correspondente permanece no CI.
Somente PostgreSQL 127.0.0.1:5433 e Redis :6379 encontrados ativos; nenhuma
credencial real foi lida ou autenticada. Sem alterações no runtime da aplicação,
contratos REST ou domínio; builds/runtime backend serão verificados pelo CI vigente.

## US2 vigente em 17/12/2026 — substitui a validação de acesso de novembro

H1 aprovado pelo responsável em PROV-018. [Plano e check prévio](plan.md). RN-SEC106-003 → FR-006 → SC-006.

- [x] T009 — Redefinir o contrato offline em contracts/local-validation.md, sem fontes privadas, mapeamento de credenciais ou login.
- [x] T010 — Substituir diagnóstico e testes, conferir inventário, saída, erros e integração ao job. H2 após o resultado e o diff.
- [ ] T011–T014 — Evidenciar rotação no marco da #99, fechar check do novo head, colher revisão e registrar integração. Sem autorização de merge.

### Evidência do recorte offline para revisão H2

- T009/T010 → RN-SEC106-003 → FR-006 / SC-006 → scripts/security/check_rotation.py, rotation-inventory.json e test_rotation.py → PR #135. O diagnóstico e os testes de autenticação foram retirados. Os comentários 4602088987 e 4602088998 tratavam de classificação de login e limpeza de sessão, etapas que deixam de existir.
- RED inicial por módulo ausente. GREEN com `python3 -B -m unittest discover -s scripts/security -p 'test_rotation.py' -v`, 15 testes sintéticos sem rede. Execução real da CLI no checkout retornou 3, PENDING, 18/18 obrigações sem evidência registrada. Não são 18 incidentes e não há prova de rotação. Nenhum valor histórico ou ambiente privado foi consultado pela US2.
- Etapa Bash extraída do YAML e executada em diretórios temporários. REFERENCED → sucesso, PENDING → aviso, INVALID → falha 2. Suítes US1 test-secret-scanner.sh e test-secret-history.sh passaram no Gitleaks fixado sem rede. PowerShell indisponível localmente. Histórico real e checks completos dependem do novo head no GitHub.
- T011 continua pendente antes do gate final da #99. H2, CI do novo head, integração e atualização final da #99 ainda pendentes. Sem autorização de merge ou promoção da #128.

### T006/T010/T012 · verificação do PR #135 após publicação

[CI 50097801018](https://github.com/DesignArtWorks/FullStack/actions/runs/50097801018), head c77af3f84c508824f4921c7911aaeb42d81e8aeb. PASS da etapa offline e PowerShell. O histórico retornou 42. Reprodução do arquivo isolado no Gitleaks v8.24.2 com saída redigida confirmou seis ocorrências de escala-secret-assignment em scripts/security/check_rotation.py. Linhas 23/55 referenciam bff.nextauth, 33/52 cms.transfer e 35/54 cms.encryption. H3 PROV-020 aprovado somente para esses fingerprints. O mapa agora parte do ID para o nome da variável, preservando os mesmos vínculos e sem alterar regras. Os 15 testes permaneceram verdes.

A mesma execução reportou 23 High e 2 Critical no lockfile npm do CMS. O arquivo do PR é idêntico ao de develop f3426c2. A árvore local da #136 é distinta. Reconciliar no gate de dependências da #99, considerando #137 sem presumir cobertura integral. A #106 não concede exceção de dependência. CON-08/09 e H2 seguem pendentes para integração.

## Retomada em 21/12/2026 · T015 · PROV-021/022

O [#135](https://github.com/DesignArtWorks/FullStack/pull/135) foi fechado sem merge por wemersonnino em 21/12 às 20h32 UTC. A timeline não registra justificativa. A [CI de a5c38a6](https://github.com/DesignArtWorks/FullStack/actions/runs/50098631897) falhou em Dependency SCA e no gate agregado. O relatório apresentado pelo mantenedor indica 23 altas e 2 críticas. O [#140](https://github.com/DesignArtWorks/FullStack/pull/140) e o [#141](https://github.com/DesignArtWorks/FullStack/pull/141) atualizaram as dependências em develop. Não reutilizar o resultado antigo como verificação desta revisão.

- [x] T015 · RN-SEC106-003 → FR-006 / SC-006 → scripts/security/check_rotation.py e test_rotation.py. Base 17240fe, incorporação do histórico a5c38a6 em 6aa9f90, correção 9c44ffab94e71d516ec49957478cc89a8be7b2fc. Mantidas as seis exceções H3 sem ampliação.
- RED no [caso reportado](https://github.com/DesignArtWorks/FullStack/pull/135#discussion_r4965298841) com alias no prefixo. Retornou 2 em vez de 3. GREEN com 17/17 em Linux tanto no diretório normal quanto com TMPDIR via symlink. Confirmados PENDING, REFERENCED e rejeição de diretório ou arquivo simbólico abaixo da raiz. Sem execução nativa em macOS.
- SC-001 a SC-004. test-secret-scanner.sh e test-secret-history.sh passaram com Gitleaks 8.24.2 por digest sem rede. A primeira montagem da cópia temporária não deu acesso ao scanner (2). Repetição com leitura habilitada nessa cópia passou para as histórias completas 17240fe e 9c44ffa. PowerShell depende da CI neste ambiente.
- SC-005/007/008. Preservados o plano histórico e as referências AWS. T011 segue pendente antes do gate final da #99. A etapa offline do workflow passou com aviso 3, 18/18 itens sem evidência. Não comprova exposição ou revogação. Segredo real exige incidente sanitizado, issue filha e bloqueio da entrega afetada até remediação.
- SC-009/010. T012–T014 exigem checks, SHA integrado e registro na #99. Push protection observada ativa em 17/11 conforme registro anterior, sem reconfirmação atual pelo conector. CON-09 histórico permanece FAIL. A integração desta fatia não fecha a #106 nem promove main (#128).

## T016

**Estado consolidado em 21/12/2026 · PROV-023.** Este quadro atualiza os registros anteriores. A #106 permanece aberta. O GitHub confirmou a [#99](https://github.com/DesignArtWorks/FullStack/issues/99) como pai das duas issues operacionais.

| Tarefa | Evidência e estado |
|---|---|
| T009/T010/T015 · FR-006 | US2 offline integrada pelo [#142](https://github.com/DesignArtWorks/FullStack/pull/142). A correção de portabilidade passou nos 17 testes em Linux com e sem alias. |
| T011 · FR-005/007 | A [#143](https://github.com/DesignArtWorks/FullStack/issues/143) acompanha os 18 itens PENDING. O verificador retornou 3 em 2b0c01a. As referências não provam revogação. Wemerson coordena o marco #103/#106/#109 antes do gate final da #99. Nenhuma rotação executada. |
| T012 · FR-009/010 | Secret Protection ativa e Push Protection marcada na [interface autenticada](https://github.com/DesignArtWorks/FullStack/settings/security_analysis) em 21/12. SC-010 confirmado por leitura de configuração. Não houve teste de push com credenciais. |
| T013/T014 · FR-009 | Head 20f6937 integrado em [2b0c01a](https://github.com/DesignArtWorks/FullStack/commit/2b0c01a) com árvore idêntica. [CI 8/8](https://github.com/DesignArtWorks/FullStack/actions/runs/50896288559), Bugbot aprovado e [registro na #99](https://github.com/DesignArtWorks/FullStack/issues/99#issuecomment-7926304379). Entrega em develop, sem promoção a main. |
| CON-09 histórico | FAIL preservado. A [#144](https://github.com/DesignArtWorks/FullStack/issues/144) acompanha a decisão formal. Nenhuma emenda ou dispensa aprovada. |

Em 21/12, a [regra de develop](https://github.com/DesignArtWorks/FullStack/settings/branches) exigia PR, branch atualizada, resolução de conversas e CI / Required Gate. Bypass, force push e exclusões estavam desabilitados. A opção de exigir aprovações formais estava desmarcada. A restauração não apaga o incidente de 08/10. Permanecem os bloqueios de governança e a separação da #128.

## T017 · Aceite técnico em develop pelo CON-09 2.0.0 · 22/12/2026

Constituição 2.0.0 vigente desde o merge do [PR #156](https://github.com/DesignArtWorks/FullStack/pull/156). Reavaliação expressa deste caso anterior registrada na [#106](https://github.com/DesignArtWorks/FullStack/issues/106).

| Condição | Estado | Evidência |
| --- | --- | --- |
| 1. Destino `develop` aprovado por Produto, Arquitetura e Segurança | Atende | Wemerson respondeu “Confirmo” em 22/12/2026 à pergunta “Confirma que a #106 encerra o escopo técnico em develop (condição 1)?”, reavaliando PROV-MAIN001 de 09/10 |
| 2. Critérios técnicos | Atende | US1 em #124; US2 offline em #142 (17/17, CI 8/8); Secret Protection e Push Protection ativas (T012) |
| 3. Obrigações posteriores vinculadas | Atende | T011 (rotação) na [#143](https://github.com/DesignArtWorks/FullStack/issues/143), sub-issue da #99, responsável Wemerson, marco antes do gate final, efeito bloqueante |
| 4. Falha histórica | Atende | FAIL de 08/10 mantido com prevenção ([#144](https://github.com/DesignArtWorks/FullStack/issues/144), T006) |

**Aceite técnico em develop, produção pendente.** Bloqueios ativos: [#143](https://github.com/DesignArtWorks/FullStack/issues/143) (rotação), [#128](https://github.com/DesignArtWorks/FullStack/issues/128) (promoção de `main`) e gate da [#99](https://github.com/DesignArtWorks/FullStack/issues/99). Este aceite não autoriza release, deploy, bypass nem redução de controles. Se alguma evidência perder validade, reabrir a #106 e revalidar.

| Tarefa | Estado |
| --- | --- |
| T001–T010, T012–T016 | DONE |
| T011 | Limpeza DONE; rotação transferida para a #143 como obrigação do gate |
| T017 | DONE |
