# Plano proposto — #173

[Entrevista e checkpoints](interview.md) · [Requisitos](spec.md) · [Ledger](tasks.md)

## Constituição 2.0.0 · antes das tarefas

| ID | Avaliação inicial | Evidência ou pendência |
|---|---|---|
| CON-01 | PASS no desenho | Spring mantém as regras de escala, BFF protege entrada. |
| CON-02 | PASS no desenho | Redis permanece infraestrutura, fora do domínio. |
| CON-03 | PENDING | Engenharia deve demonstrar autorização e isolamento entre tenants. |
| CON-04 | PENDING | Produto e Arquitetura devem aprovar a política de falhas e duplicidade. |
| CON-05 | PASS documental | Somente agregados sintéticos. Revalidar logs na implementação. |
| CON-06 | PENDING | Aprovar e testar 503, 429 e conflitos. |
| CON-07 | PENDING | Validar mensagem de indisponibilidade sem indicação falsa de sucesso. |
| CON-08 | PENDING | Testes e CI da mudança ainda não executados. |
| CON-09 | PENDING | Branch dedicada a partir de develop. PR e revisão futuros. |

## Impacto, arquivos e testes previstos

H1 antes de código existente. Começar por testes negativos nas duas aplicações.

- Spring em Backend/java-app1/demo. Revisar DistributedLockService, PublicEndpointProtectionService, ScheduleCyclePublicationService, tratamento central de exceções, application.yml e OpenApiController. Ampliar DistributedLockIntegrationTest, ScheduleCyclePublicationIntegrationTest e PublicEndpointProtectionServiceTest.
- Next em Frontend/web-app3/escala. Revisar src/lib/bff/rate-limit.ts e rotas de contato, leads, Google, cadastro e recuperação/redefinição de senha. Simular falha antes do proxy. O cliente original usava apenas TCP. A T005 acrescenta TLS verificado.
- Testar contagem com TTL, disputa, perda da conexão e retomada. Validar leitura de configuração por ambiente, TLS e permissões mínimas com credenciais sintéticas. Comparar o suporte de clientes à topologia antes de introduzir dependência. Avaliar [TLS](https://docs.aws.amazon.com/AmazonElastiCache/latest/dg/in-transit-encryption.html) e [failover](https://docs.aws.amazon.com/AmazonElastiCache/latest/dg/AutoFailover.html).
- Recuperação por PR com configuração segura já validada. Se a exclusão ou o limite estiverem incertos, suspender operações dependentes e reconciliar resultados antes de repetir gravações. Não reativar memória em produção.

## Constituição antes do PR

Repetir CON-01 a CON-09 com artefatos, responsáveis e resultados reais. Pendente até revisão e implementação. Não há autorização de merge ou deploy.

## Contrato executado após H1

A propriedade REDIS_ALLOW_MEMORY_FALLBACK exige o valor literal true. O padrão é recusar. Spring requer exatamente um perfil ativo, development ou test. No BFF, NODE_ENV deve ser development ou test e APP_ENV, se fornecido, deve coincidir. A opção local afeta somente o processo e não é adequada para réplicas. Não usar a opção como estratégia de recuperação em homologação ou produção.

Em falha antes da decisão, HTTP 503 com código SERVICE_UNAVAILABLE, mensagem genérica, status, errorId, correlationId e X-Correlation-ID. O limite excedido continua em 429 e o bloqueio ocupado mantém a regra de conflito. Consultar [evidências](tasks.md). Não repetir gravações sem reconciliar o resultado anterior.

- Spring aplica a política antes de prosseguir com contato, leads, geração de escala, publicação, retificação e arquivamento. O contador exige expiração confirmada. O lock exige confirmação explícita. Perda do lock após aquisição e liberação atômica ficam em T004.
- BFF protege contato, leads, Google, cadastro e as duas rotas de recuperação de senha. Falhas no protocolo, na autenticação ou no prazo de 700 ms interrompem a decisão. REDIS_URL prevalece sobre host e porta. A T005 restringe o transporte sem TLS ao desenvolvimento e teste explícitos.
- Para recuperar, verificar configuração privada, credenciais e conectividade, reiniciar consumidores afetados e confirmar prontidão, contadores, expiração e rejeição de excesso. Não registrar valores de chaves ou credenciais.

### Revisão H2

CON-01, CON-02, CON-05, CON-06 e CON-08 com evidências locais da fatia. CON-03 e CON-04 aguardam resultados distribuídos, CON-07 aguarda revisão de experiência, CON-09 aguarda revisão humana e PR. Revalidar todos antes do PR.

## T004 · revisão antes da segunda fatia

Base a91b2bc. Ações diferentes do mesmo ciclo devem competir pelo mesmo recurso. Testar com processos reais, credenciais geradas e bancos descartáveis. A expiração da chave não pode abrir uma segunda transação de mutação. A liberação deve comparar a titularidade atomicamente. Usar a transação já existente no PostgreSQL como proteção adicional sem alterar tabelas, API ou dependências.

CON-01 e CON-02 preservam autoridade do Spring. CON-03 e CON-04 exigem teste entre empresas, disputa, expiração e recuperação. CON-05 exige descarte e somente evidências agregadas. CON-06 e CON-07 preservam 409 e 503 e não mudam telas. CON-08 exige reproduzir a falha e repetir a suíte. CON-09 mantém revisão e PR pendentes. TLS, ElastiCache e promoção ficam fora desta etapa.

## Execução da T004 · duas réplicas locais

Usar checkout limpo sem arquivos privados, Docker Linux com imagens postgres:17, redis:7.4-alpine e maven:3.9-eclipse-temurin-25 disponíveis, Python 3, Java 25, Node 26 e pnpm. Gerar o JAR do Spring com o perfil Maven integration e o build de produção do Next antes de chamar, na raiz, `python3 -Bu scripts/security/redis-replicas.py`. O teste cria dois processos Next e dois contêineres Spring em homolog, com um PostgreSQL e um Redis autenticado exclusivos. As portas publicadas são efêmeras em loopback. A massa é sintética. O teste encerra processos, contêineres e rede no bloco de limpeza. Não executar em checkout que contenha configurações privadas.

### Garantias e limites

- O servidor deriva a empresa do solicitante autorizado. Publicação, retificação e arquivamento usam a mesma chave por empresa e ciclo. Geração usa empresa, ano e mês. A consulta do ciclo permanece filtrada pela empresa.
- Dentro da transação Spring, o PostgreSQL mantém um bloqueio consultivo por recurso até commit ou rollback. O hash de 64 bits pode provocar contenção adicional por colisão. O mecanismo pressupõe o mesmo PostgreSQL e transações efetivas em todos os escritores. Chamadas isoladas fora de transação não têm essa proteção adicional.
- A liberação no Redis compara o titular e apaga a chave na mesma operação Lua. Quando há transação, a liberação roda após a conclusão, inclusive no rollback. O cliente precisa das permissões de execução de script no ambiente gerenciado. Após morte abrupta, aguardar o TTL. Um erro de limpeza pode atrasar outra tentativa, sem autorizar exclusão indiscriminada.
- O TTL de quatro segundos é exclusivo do ensaio. Não há mudança dos tempos padrão. A versão otimista e a verificação de estado do ciclo permanecem. Repetir a publicação do ciclo já publicado não altera a versão. Isso não constitui idempotência geral da geração mensal, de pagamentos ou de mensagens.
- As chaves de ciclo mudam nesta fase. Evitar sobrepor réplicas antigas e novas durante mutações. Drenar operações antes de substituir a versão ou reverter por PR. Reconciliar estados no banco antes de tentar novamente. Não limpar o Redis para recuperar operações.
- O teste de queda não substitui a homologação de ElastiCache, TLS, failover do banco ou partições de rede. A #99 continua bloqueada.

### Constitution Check local após #180

CON-01 e CON-02 preservados na sincronização, sem mudança de responsabilidade. CON-03 e CON-04 têm evidências locais de isolamento, disputa e recuperação em T004. CON-05 usa dados sintéticos e resultados agregados. CON-06 conserva os contratos de conflito e indisponibilidade. CON-07 mantém revisão de experiência pendente. CON-08 tem resultados locais no ledger e aguarda CI. CON-09 aguarda revisão e PR. Revalidar antes da publicação da branch. Mantém-se o rollback de T004.

### T005 · antes da implementação

Decisão de arquitetura no dossiê. CON-01/02 preservados nos adaptadores Node TLS e Spring Lettuce existentes. CON-03/04 mantêm isolamento, locks e vedação a replay. CON-05 exige segredos efêmeros e saídas agregadas. CON-06/07 mantêm 503 sem dados do provedor. CON-08 exige testes de TLS, ACL, reconexão e regressão de T004. CON-09 permanece pendente de PR e CI. Engenharia valida no laboratório. Segurança e Arquitetura validam o ambiente gerenciado posteriormente.

### T005 · implantação e recuperação

- Usar o DNS do endpoint primário privado, sem sharding. Injetar por serviço `REDIS_HOST`, `REDIS_PORT`, `REDIS_TLS=true`, `REDIS_USERNAME` e `REDIS_PASSWORD`. Não compartilhar usuários nem guardar valores em arquivos versionados. No BFF deixar `REDIS_URL` vazia ou usar rediss com usuário e senha codificados na URL. O esquema e a opção TLS devem concordar. No Spring usar somente propriedades separadas.
- O BFF usa TLS 1.2 ou superior, aguarda AUTH antes das escritas e limita a operação a 700 ms. O Spring exige TLS e verificação de hostname fora dos perfis locais, limita conexão e comando a 2 s cada. Não é um limite global do HTTP. O Lettuce recusa comandos desconectados e filtra reenvios na reconexão. Ver [opções do Lettuce](https://redis.github.io/lettuce/advanced-usage/client-options/). Se a configuração do Spring for inválida a inicialização para. Falhas de transporte em execução levam a 503 nas operações dependentes.
- O BFF só incrementa e expira chaves escala:bff:*. O Spring usa escala:public:*, escala:schedule-cycle:* e escala:schedule-generate:*. Validar na homologação as permissões de health, contagem, expiração e locks com Lua. O usuário de inspeção do laboratório é exclusivo das fixtures. Nunca criar esse usuário na AWS.
- Reproduzir T004 com OpenSSL e keytool disponíveis. O script gera CAs e credenciais descartáveis em memória, usa porta apenas TLS, valida cadeia, nome, isolamento das ACLs e substituição de credenciais. No laboratório o truststore é temporário. Manter a confiança normal do runtime na AWS. Não instalar a CA de teste.
- Renovação planejada exige distribuir credenciais novas, substituir clientes, verificar contadores, readiness e locks e retirar as antigas, encerrando conexões preexistentes. Em incidente revogar primeiro e aceitar indisponibilidade. Não há atualização dinâmica de variáveis de ambiente.
- Rollback por PR com drenagem e reconciliação no PostgreSQL. Usar apenas versão que mantenha TLS e bloqueio seguro. Na ausência dela, manter operações suspensas e corrigir à frente. Não recuperar segredo revogado nem repetir mutação incerta.
- Bloqueio de publicação #99/#33. A correção do docker-compose.prod.yml substitui o Redis embutido por DNS privado e exige as duas entradas de senha. Ver [ambientes](../../docs/ambientes.md). Antes de publicar, validar o manifesto de destino, rede privada, DNS, cadeias de confiança, ACLs, métricas e failover real em homologação. Este laboratório não prova failover do ElastiCache.

### FR-04 · revisão antes da fatia de telemetria

CON-01/02 preservam decisões nos serviços e observação nos adaptadores. CON-03/04 mantêm autorização, bloqueios e fallback inalterados. CON-05 limita dimensões à operação e ao resultado, sem entrada do cliente. CON-06/07 preservam erros e UX existentes, sem nova rota. CON-08 exige RED/GREEN, suíte, ensaio e CI. CON-09 mantém Draft, sem merge. Engenharia valida o comportamento local e Segurança revisa o monitoramento gerenciado antes de produção.

### Operação de FR-04 · indisponibilidade do Redis

O Spring incrementa o contador Micrometer `escala.redis.failures` por processo. Tags fechadas `operation` e `outcome`. Um erro de transporte ou retorno inconclusivo no limite de requisições ou aquisição de lock incrementa `rate_limit` ou `lock_acquire`, com `blocked` (503) ou `local_fallback` (opt-in local). Falha de transporte na liberação após a transação usa `lock_release` e `cleanup_failed`. Conflito normal, limite atingido e perda de titularidade não são indisponibilidade. O Actuator só expõe health. Coletar os contadores por integração privada de observabilidade na homologação, sem tornar públicas as métricas.

O BFF registra em stderr a primeira falha do contador e, se houver novas falhas, no máximo uma amostra por minuto por resultado e instância do módulo. Campos fixos `metric`, `service=bff`, `operation=rate_limit`, `outcome` e `total` cumulativo desde a inicialização. Calcular variações por instância antes de agregar, considerando reinícios. O último intervalo pode não aparecer se não houver outra falha. Ausência de log não comprova recuperação. Nenhum rótulo inclui URL, causa livre, chave, usuário ou tenant.

Investigar qualquer incremento de bloqueio ou limpeza e qualquer fallback em ambiente gerenciado. Correlacionar com 503, readiness e liveness. Readiness degradada com liveness saudável pede revisão do DNS, CA, ACL, disponibilidade e latência. Não reiniciar automaticamente todas as réplicas. Pausar mutações afetadas, aguardar TTL e reconciliar o PostgreSQL. Validar recuperação com readiness e operação sintética controlada antes de retomar tráfego. Manter bloqueados os casos de resultado incerto até reconciliação. Não remover locks de terceiros ou desativar TLS.

O laboratório testa degradação do Spring e o comportamento do BFF por requisição. A rota de saúde do Next verifica somente o processo. Coleta externa, alarmes e failover gerenciado devem ser comprovados em #33/#99.
