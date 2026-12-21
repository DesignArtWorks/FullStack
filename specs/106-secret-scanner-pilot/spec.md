# Especificação — scanner histórico e inventário de rotação

Spec 106-secret-scanner-pilot · Issue #106 aberta · US1 e US2 integradas em develop. H2 da US2 registrado em PROV-022.
Origem vigente da US2 em [interview.md](interview.md), PROV-018/019. Os registros de outubro e novembro preservam o contexto original.

## Acompanhamento operacional em 21/12/2026

Conforme PROV-023, a [#143](https://github.com/DesignArtWorks/FullStack/issues/143) acompanha a execução e a evidência de FR-007 antes do gate final da #99. A [#144](https://github.com/DesignArtWorks/FullStack/issues/144) acompanha a decisão de governança de FR-009. O FAIL histórico continua válido. A configuração de FR-010 foi reconfirmada na interface do repositório. Ver [estado das tarefas](tasks.md#t016). O escopo de main continua na #128.

## Problema, ator e valor

A US1 detecta ocorrências históricas em develop e no head da entrega. O mantenedor precisa acompanhar a configuração e a rotação sem usar credenciais. Um resultado limpo do scanner não comprova revogação. A #99 permanece aberta.

## Histórias priorizadas

### US1 — scanner e controles demonstráveis (P1, MVP)

Como mantenedor, quero que o PR execute a detecção histórica e controles negativos para distinguir scanner funcional, ocorrência aceita, finding bloqueante e erro de execução.

- Dado um segredo sintético introduzido e removido do HEAD em repositório isolado, o scanner deve detectar o commit antigo sem acesso a serviço externo.
- Dada uma exceção específica aprovada, ela permite somente a ocorrência correspondente; nova cópia, arquivo ou outra ocorrência continua detectável.
- Dado um PR, a cobertura declarada corresponde ao histórico efetivamente materializado de develop e da branch do PR.
- Erro de checkout/scanner não é ausência de finding; placeholders aceitos não fazem todos os testes negativos passarem silenciosamente.

### US2 — configuração defensiva e inventário de rotação

Como mantenedor, quero verificar offline a cobertura das declarações de configuração de Spring, Next/BFF, PostgreSQL, Strapi e Redis e acompanhar pendências de rotação por referência, sem autenticar.

PROV-018 substitui AB-003. Sem leitura de ambientes privados, valores históricos, chamadas externas ou execução de clientes. AB-001 mantém bloqueada a entrega com segredo real até remediação em issue filha.

## Regras de origem

| ID estável | Regra | Fonte / responsável |
| --- | --- | --- |
| RN-SEC106-001 | Scanner cobre história de develop e branch do PR; erros de execução não são PASS | PROV-006/015; #99 / Wemerson |
| RN-SEC106-002 | Exceções revisáveis só para placeholders, fictícios de teste e falso positivo comprovado; controles negativos isolados continuam detectados | PROV-007/008/013; Wemerson |
| RN-SEC106-003 | Conferir modelos e inventário offline, sem autenticação nem valores em saída | PROV-018/019, revisão de 17/12 |
| RN-SEC106-004 | Valores históricos são expostos; limpeza requer plano específico; rotação local antes do gate final #99 | PROV-003/004/005/017; Wemerson |

### Aceite por regra

| Campo | RN-SEC106-001 | RN-SEC106-002 |
| --- | --- | --- |
| ID/origem/FR/US | PROV-006/015; FR-001/003; US1 | PROV-007/008/013; FR-002/003/004; US1 |
| Pré-condições | Refs aprovadas materializadas; scanner disponível | Ocorrência redigida identificável; justificativa e revisão |
| Atores autorizados | CI e mantenedor local | Wemerson revisa; agente não fabrica aprovação |
| Tenant | Global: controle do repo; sem dados de tenant | Global: controle do repo; sem autorização runtime |
| Happy path | Finding detectado, cobertura declarada verdadeira | Exceção exata permite ocorrência aprovada |
| Bordas/invariantes | Segredo removido do HEAD detectável; outras refs fora do recorte | Reintrodução/sibling continua detectado; credencial real não vira falso positivo |
| Erros | Scanner/checkout indisponível falha explicitamente | Exceção malformada/ampla rejeitada; não aceita por silêncio |
| Efeitos colaterais | Resultado/artefato redigido; sem autenticação | Alteração de allowlist rastreada/revisada |
| Concorrência/idempotência | Varredura somente leitura, resultado por snapshot; reexecução não altera Git | Mesma exceção aplicada ao mesmo fingerprint; não amplia alcance |
| Observabilidade | Ref/SHA, regra, caminho, status; nunca valor secreto | ID da ocorrência/decisão/revisor; sem valor |
| Testes | Fixtures isoladas, história, erro do scanner/cobertura | Placeholder, falso positivo revisado, exceção exata e nova ocorrência |

| Campo | RN-SEC106-003 | RN-SEC106-004 |
| --- | --- | --- |
| ID/origem/FR/US | PROV-018/019, FR-006, US2 | PROV-003/004/005/017; FR-005/007; remediação operacional |
| Pré-condições | Modelos e inventário versionados | Inventário redigido, refs/clones identificados; AB-002 resolvida |
| Atores autorizados | CI e mantenedor | Wemerson coordena; execução depende de plano específico |
| Tenant | Global, sem dados de tenant | Global ao repo; não alterar dados de negócio |
| Happy path | Cobertura completa e referência de evidência por item tratado | Código sanitizado; histórico no recorte aprovado verificado; rotação evidenciada no marco |
| Bordas/invariantes | Sem rede, sem tentativa de acesso, sem liberar finding | Outras cópias podem persistir; limpeza não revoga; não bypass de protections |
| Erros | Entrada inválida difere de pendência | Conflito/perda de refs impede execução; backup/recovery sujeitos ao plano |
| Efeitos colaterais | Somente leitura | SHAs/refs e sessões/chaves podem mudar; coordenar antes |
| Concorrência/idempotência | Determinístico para o mesmo checkout | Operação única coordenada; não repetir rewrite/force-push automaticamente |
| Observabilidade | Contagens e estado sem valores | SHAs/refs afetadas, operador, prova redigida, plano de recuperação |
| Testes | Fixtures sintéticas, omissão, duplicata, erro, ausência de efeitos | Ensaio em cópia isolada e nova varredura; nenhuma execução autorizada nesta preparação |

## Requisitos e sucesso

| FR | Comportamento | Origem / história | Critério de sucesso |
| --- | --- | --- | --- |
| FR-001 | Inspecionar todo histórico aprovado, com cobertura de refs/SHA verificável | RN-001; US1 | SC-001: segredo removido do HEAD continua detectado |
| FR-002 | Aceitar apenas exceções específicas justificadas/revisadas | RN-002; US1 | SC-002: exceção não oculta outra ocorrência nem sua reintrodução |
| FR-003 | Provar detecção por controles sintéticos isolados sem credencial externa real | RN-001/002; US1 | SC-003: PEM/GitHub/Slack/AWS detectados, placeholder permitido; erro de execução distinguido |
| FR-004 | Finding externo real/suspeito bloqueia até análise; não autenticar externamente | RN-002/003; US1 | SC-004: nenhum request externo de validação; findings não aceitos não viram PASS |
| FR-005 | Preparar limpeza de código/histórico sem execução implícita | RN-004; operação | SC-005: inventário redigido e plano de impacto/recovery revisados antes de executar |
| FR-006 | Verificar configuração declarada e inventário de rotação dos cinco serviços offline, sem autenticação | RN-SEC106-003, US2, PROV-018/019 | SC-006: distinguir inventário consistente com referências, pendência de rotação e configuração inválida. Rejeitar omissões e duplicatas, sem revelar entradas nem liberar findings. Ver [contrato](contracts/local-validation.md). |
| FR-007 | Registrar aceitação temporária local e marco de rotação | RN-004 | SC-007: owner Wemerson, #103/#106/#109 antes do gate final #99; sem alegação de revogação |
| FR-008 | Preparar referências à AWS conforme ADR-005, sem recursos novos | PROV-014 | SC-008: documentação não contém valor secreto nem provisionamento |
| FR-009 | Corrigir estado dos controles e manter trilha tarefa/commit/PR | PROV-002/016; controles | SC-009: docs correspondem ao workflow/resultados efetivos; ledger distingue preparado/integrado |
| FR-010 | Verificar disponibilidade de push protection e registrar próximo passo | Aceite #99 | SC-010: configuração real consultada ou pendência explícita AB-004; nenhuma ativação inventada |

RN-001/002/003/004 abreviam RN-SEC106-001/002/003/004 somente nesta tabela.

## Limites e exclusões

Sem contrato REST novo, sem mudança em domínio de escala/tenant, sem refatoração transversal hexagonal, sem SDK AWS/runtime novo, sem aplicação de infraestrutura. Campos sensíveis são manipulados localmente em memória e relatórios redigidos; jamais versionar .env, tokens, saída raw do scanner ou fingerprint de dispositivo/dados pessoais desnecessários. Não declarar #99 concluída, promover main ou fazer deploy por finalizar o MVP.

A US2 não modifica a allowlist da US1. Valores locais reais não são falsos positivos. Se não houver resolução, registrar finding e manter integração pendente; não relaxar o scanner para conseguir CI verde. A indisponibilidade de validação local não deve ser generalizada como permissão para ignorar segredos externos.

## Definition of Ready

- [x] Problema, responsável, fontes e modo por fases registrados.
- [x] Dossiê com respostas reais, canônicas, fases/categorias e refinamentos.
- [x] Contrato CLI revisado, sem alteração no runtime da aplicação. Sigilo e escopo definidos.
- [x] US1 independente do inventário defensivo e da remediação histórica.
- [x] H1 do plano/entendimento US1 confirmado por Wemerson.
- [x] US2 sem autenticação aprovada em PROV-018. AB-001 mantida. AB-003 substituída.

Spec proposta não libera implementação. Critérios de saída por recorte estão em [tasks.md](tasks.md).

H1 US1 e H1 US2 aprovados nos respectivos recortes. H2 da nova US2, rotação e integração continuam separados. Consultar [ledger](tasks.md).
