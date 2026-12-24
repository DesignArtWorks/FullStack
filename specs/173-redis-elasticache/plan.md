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
