# Especificação proposta — #173 · Security P1

[Entrevista](interview.md) · [Plano](plan.md) · [Tarefas](tasks.md) · [Gate #99](https://github.com/DesignArtWorks/FullStack/issues/99)

## Problema, ator e valor

Um gestor precisa de publicação única e cada usuário deve estar sujeito aos limites comuns entre réplicas. Uma cópia de estado por processo perde essas garantias. Origem no ensaio da #143. H1 aprovado para a política de falhas de US1 conforme o dossiê.

## US1 · P1 · Operações protegidas durante falhas

- FR-01 / SC-01. Quando não for possível obter uma decisão distribuída, interromper antes dos efeitos da operação e retornar 503 sanitizado e correlacionável. Preservar 429 para limite excedido e o conflito já definido para lock ocupado. Bloquear memória em homologação, produção e perfil ausente ou ambíguo. Permitir opção explícita somente em desenvolvimento e testes. Não afetar rotas independentes.
- FR-02 / SC-02. Duas réplicas devem compartilhar contagem e expiração por janela. Garantir exclusão por recurso e tenant, inclusive em aquisição concorrente. Não liberar lock de outro titular. Testar expiração durante operação, resposta perdida e failover. Exigir salvaguarda transacional ou idempotência antes de considerar garantida a publicação única se o lock for perdido.
- FR-04 / SC-04. Registrar indisponibilidade com métricas sem identificadores sensíveis. Verificar liveness independente e readiness degradada. Documentar erros no OpenAPI manual e no BFF. Preservar autenticação, autorização, isolamento por empresa e auditoria.

## US2 · P1 · Conexão gerenciada

- FR-03 / SC-03. Spring e BFF devem autenticar em endpoint privado configurável, validar cadeia e hostname TLS, rejeitar certificados inválidos e impedir downgrade. Confirmar suporte do cliente à topologia escolhida, renovação de credencial e reconexão sem registrar URI, segredo ou dados pessoais.
- FR-05 / SC-05. Exigir CI e evidências de testes em ambiente descartável. Separar homologação real de failover e recuperação em AWS no gate da #99, vinculada à #33. A conclusão local não autoriza produção.

## Limites e prontidão

Sem provisionamento ou custos nesta fase. A #143 registrou a autenticação local em #177 e o inventário em #180. A configuração local não comprova TLS ou failover do ElastiCache. Preservar #136 e main. Arquitetura da T005 aprovada no dossiê. A homologação AWS segue pendente.

FR-03 também cobre docker-compose.prod.yml. Exigir DNS externo e credenciais distintas por serviço, TLS obrigatório e nenhum servidor Redis embutido. A configuração local da #143 permanece independente.
