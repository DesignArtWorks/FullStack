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
- Next em Frontend/web-app3/escala. Revisar src/lib/bff/rate-limit.ts e rotas de contato, leads, Google, cadastro e recuperação/redefinição de senha. Simular falha antes do proxy. O cliente usa socket TCP e lê REDIS_URL primeiro. Apenas mudar o esquema da URL não habilita TLS.
- Testar contagem com TTL, disputa, perda da conexão e retomada. Validar leitura de configuração por ambiente, TLS e permissões mínimas com credenciais sintéticas. Comparar o suporte de clientes à topologia antes de introduzir dependência. Avaliar [TLS](https://docs.aws.amazon.com/AmazonElastiCache/latest/dg/in-transit-encryption.html) e [failover](https://docs.aws.amazon.com/AmazonElastiCache/latest/dg/AutoFailover.html).
- Recuperação por PR com configuração segura já validada. Se a exclusão ou o limite estiverem incertos, suspender operações dependentes e reconciliar resultados antes de repetir gravações. Não reativar memória em produção.

## Constituição antes do PR

Repetir CON-01 a CON-09 com artefatos, responsáveis e resultados reais. Pendente até revisão e implementação. Não há autorização de merge ou deploy.

## Contrato executado após H1

A propriedade REDIS_ALLOW_MEMORY_FALLBACK exige o valor literal true. O padrão é recusar. Spring requer exatamente um perfil ativo, development ou test. No BFF, NODE_ENV deve ser development ou test e APP_ENV, se fornecido, deve coincidir. A opção local afeta somente o processo e não é adequada para réplicas. Não usar a opção como estratégia de recuperação em homologação ou produção.

Em falha antes da decisão, HTTP 503 com código SERVICE_UNAVAILABLE, mensagem genérica, status, errorId, correlationId e X-Correlation-ID. O limite excedido continua em 429 e o bloqueio ocupado mantém a regra de conflito. Consultar [evidências](tasks.md). Não repetir gravações sem reconciliar o resultado anterior.

- Spring aplica a política antes de prosseguir com contato, leads, geração de escala, publicação, retificação e arquivamento. O contador exige expiração confirmada. O lock exige confirmação explícita. Perda do lock após aquisição e liberação atômica ficam em T004.
- BFF protege contato, leads, Google, cadastro e as duas rotas de recuperação de senha. Falhas no protocolo, na autenticação ou no prazo de 700 ms interrompem a decisão. REDIS_URL prevalece sobre host e porta. Nesta fase somente redis:// com usuário padrão é suportado. rediss:// e usuários nomeados não são convertidos para conexões sem TLS.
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
