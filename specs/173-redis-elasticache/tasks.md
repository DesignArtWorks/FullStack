# Tarefas — #173

[Especificação](spec.md) · [Plano e Constitution Check](plan.md) · [Dossiê](interview.md)

- [x] T001 · Registrar origem #143, vínculo #99, escopo e base.
- [x] H1 · Wemerson autorizou FR-01 e a parte de FR-04 relativa à primeira fatia, testes e recuperação local.
- [x] T002 · US1 FR-01 e FR-04 → SC-01 e SC-04. Escrever testes RED de queda, senha inválida, timeout e configuração ausente no Spring e BFF. Verificar ausência de efeitos.
- [x] T003 · US1 FR-01 e FR-04 → SC-01 e SC-04. Implementar comportamento aprovado, atualizar contrato e provar GREEN.
- [x] H2 · Wemerson aprovou 40d0426 e a91b2bc na conversa e autorizou T004 em ambiente descartável.
- [x] T004 · US1 FR-02 → SC-02. Provar limites, concorrência, expiração, recuperação e isolamento em duas instâncias.
- [x] T005 · US2 FR-03 → SC-03. Validar autenticação, TLS, certificado inválido e reconexão nos dois clientes.
- [x] T006 · FR-05 → SC-05. Testes, lint, typecheck, builds, Docker, health, Swagger/OpenAPI, SCA, scanner, CON-01 a CON-09, PR e checks.
- [x] T007 · Vincular resultados e rollback à #99. Manter homologação e promoção pendentes até decisões próprias.

## Ledger

23/12/2026 · Base 0c32fd4093f7eba3b112daac762aae335aca4a20 · security/issue-173-redis-elasticache. Abertura autorizada por Wemerson. T001 documental. Os resultados da #143 são a linha de base. H1 e H2 pendentes. Sem implementação, PR ou integração.

### Primeira fatia · H1 aprovado, H2 pendente

Wemerson aprovou a política no chat e autorizou implementação e ensaio local. T002 e T003 → 40d0426ae4372ba8c3e319dca2ef50dac6c76258. Implementação local sem publicação, merge ou deploy.

| Verificação | Evidência da execução local |
|---|---|
| FR-01, SC-01 RED | PublicEndpointProtectionServiceTest não lançou erro no timeout. As seis rotas Playwright chegaram ao mock sem Redis e retornaram 404 em vez de 503. |
| FR-01/FR-04 GREEN | Maven Java 25 com perfil integration e package, 212 testes sem falhas, erros ou skips. Surefire confirmou 83 testes de integração em 20 suítes. RedisFailurePolicyTest cobre opt-in e perfis ambíguos. ScheduleCyclePublicationServiceTest verifica que não há gravação sem lock. |
| SC-01/SC-04 BFF | Node 26, 20 testes Playwright aprovados, incluindo redis-policy e redis-counter. Cobertura de seis rotas, autenticação recusada, timeout, resposta parcial, expiração e recuperação. Typecheck e build aprovados. ESLint sem erros, 77 avisos. |
| Controles | 26 testes Python de segurança aprovados e verificação Compose aprovada. Inventário #143 permaneceu com seis pendências, saída 3. Trivy da CI sem HIGH/CRITICAL bloqueantes em Java, frontend, CMS e ação Maven. Persistem avisos sobre SBOM externo e hashes não suportados. Nenhuma exceção nova. |

### Recuperação local

JAR Spring em Docker Java 25 com perfil homolog, PostgreSQL 17 e Redis 7.4 descartáveis e Next.js em modo production no loopback. Credenciais sintéticas. Opção de memória ligada deliberadamente nos dois serviços para provar o veto em ambientes protegidos. Saúde, Swagger e OpenAPI retornaram 200. OpenAPI declarou 503 nos seis POSTs afetados.

1. A rota de contato retornou três respostas 200 e oito 429 com limite de ensaio do Spring em três. Contadores de 11 no BFF e 10 no Spring com TTL.
2. Redis interrompido e depois recriado com senha diferente. Em ambos os casos o BFF e o Spring direto retornaram 503 correlacionado, readiness 503 e liveness 200. Nenhuma chave com senha desatualizada. Após corrigir apenas o BFF, o 503 do Spring também foi propagado.
3. Após recriação e reinício coordenado com credenciais compatíveis, readiness 200 e os mesmos contadores, TTL e respostas do cenário inicial. O ensaio não comprova failover automático. Nenhum acesso a AWS.

H2 deve revisar este diff e a [política operacional](plan.md). Permanecem T004 a T007, incluindo telemetria operacional, teste em duas réplicas, TLS, failover real e gates remotos. Sem aceite de produção.

### T004 · H2 aprovado · 23/12/2026

Wemerson autorizou a segunda fase após 40d0426 e a91b2bc. FR-02 → T004 → SC-02 → DistributedLockIntegrationTest e [ensaio das réplicas](../../scripts/security/redis-replicas.py) → 975d9f87ad64a1b6f1605c9a80b838aa00c3cca1. Execução e limitações no [plano](plan.md).

- RED. Retificar e arquivar o mesmo ciclo adquiriram locks simultâneos antes da correção. Em seguida, o primeiro ensaio real mostrou a chave liberada antes do flush de commit do JPA.
- GREEN. A chave por empresa e ciclo, a proteção transacional do PostgreSQL e a liberação atômica após conclusão passaram em duas execuções completas do ensaio. Java 25, pacote com perfil integration, 214 testes, incluindo 85 de integração em 20 suítes, sem falhas, erros ou skips. Os testes de geração cobrem perda de chave com duas transações independentes e recuperação após rollback. 26 testes Python, verificação do Compose e scanner do diff de código aprovados.
- Dois Spring em Docker e dois Next em modo de produção local. Swagger, OpenAPI e prontidão verificados. Doze contatos sintéticos em paralelo, seis respostas 200 e seis 429. Contador BFF 12 e Spring 10, ambos com expiração.
- Duas empresas. Acesso cruzado recusado e empresa independente pôde publicar. A segunda réplica recebeu 409 durante a publicação em curso, inclusive após expirar a chave. Repetir após commit conservou a versão única no banco.
- Interrupção da JVM durante retificação, rollback, bloqueio órfão até TTL e uma única retificação pela sobrevivente. Com Redis indisponível, arquivamento retornou 503 sem gravar. Após reconexão, arquivamento confirmado.
- Dados sintéticos e descarte dos recursos do ensaio. Sem teste de cobrança, envio externo, AWS, alteração do Redis local ou da #136. T005 e gates remotos pendentes. Sem push, PR, merge ou promoção nesta fase.

### Revalidação local da US1 após #180

Retomada solicitada por Wemerson. A sincronização local 0852db0 incorporou develop 2cb6388 à entrega f1dcd5c. Nenhuma mudança funcional adicional.

- T004 → SC-02. O ensaio scripts/security/redis-replicas.py com duas réplicas de Spring e duas de Next, PostgreSQL e Redis descartáveis confirmou Swagger, OpenAPI, contadores 12 e 10 com TTL, seis HTTP 200 e seis HTTP 429. Isolamento por empresa e publicação única passaram mesmo após expiração e repetição.
- A interrupção da réplica titular causou rollback. Após expirar a chave órfã, a outra réplica realizou uma única retificação. A indisponibilidade do Redis bloqueou a gravação com 503. O arquivamento passou após reconexão.
- T006 parcial. Java 25 com mvn -Dapi.version=1.44 -Pintegration clean package, 220 testes sem falhas, erros ou skips. Passaram 28 testes Python e 20 Playwright. Node 26, typecheck e build aprovados, lint com 77 avisos e zero erros. Trivy 0.74.0 sem HIGH ou CRITICAL bloqueante no SBOM Java e nos três lockfiles JS conforme política da CI.
- T005 aguarda decisão de arquitetura. Permanecem telemetria de FR-04, homologação gerenciada, revisão pré-PR, CI remota e T007. Sem aceite de produção.

### T005 · FR-03 → SC-03 · aceite local do laboratório

- Aprovação de Wemerson no dossiê. RED em bf0fef3 com seis conexões indevidas no teste do BFF. GREEN em 4803a77 com RedisTransportConfigurationTest e redis-counter.spec.ts. AUTH precede gravações, sem repetição na perda de resposta simulada do BFF. O teste Spring verifica a política do Lettuce, sem simular perda de pacote no provedor.
- RED do teste de Compose contra o serviço Redis sem TLS. GREEN em 4ae0e95 com docker compose config sintético, check_compose_exposure.py e test_compose_exposure.py. A ausência individual de REDIS_HOST, REDIS_SPRING_PASSWORD ou REDIS_BFF_PASSWORD impede renderização. Compose de desenvolvimento preservado.
- scripts/security/redis-replicas.py e redis_lab_tls.py com Redis 7.4, PostgreSQL 17, Spring real em Docker e Next real no host. Repetição de T004 aprovada. Cadeia inválida, hostname incorreto e credenciais revogadas bloquearam ambos os clientes com 503 e liveness 200. ACLs separadas, reconexão e troca de clientes com novas credenciais aprovadas. Health, Swagger e OpenAPI validados em homolog local.
- Variáveis Redis renderizadas do Compose com endereço e credenciais do laboratório. Em production, OpenAPI indisponível publicamente, seis contatos sem token retornaram 400 e o sétimo 429. Os dois contadores registraram sete com TTL. Não houve envio ao Google. O Compose ainda precisa injetar RECAPTCHA_SECRET no Spring e disponibilizar a chave pública no build do Next antes de validar contato real. Acompanhar no gate #99/#143. A pilha de produção completa e o failover gerenciado permanecem sem homologação.
- T006 parcial. Java 25, mvn -o -B -Dapi.version=1.44 -Pintegration clean package passou com 222 testes, zero falhas, erros ou skips. Python 29 e Playwright 21 passaram. Node 26, typecheck, lint com 77 avisos e zero erros e build passaram. Trivy 0.74.0 sem HIGH ou CRITICAL bloqueante nos quatro alvos. Inventário local com cinco pendências em 18. Sem mudança de credenciais reais.
- CON-01/02 preservados nos adaptadores, CON-03/04 revalidados por T004 e T005, CON-05 evidências sintéticas, CON-06 contratos preservados, CON-07 revisão de experiência pendente, CON-08 CI pendente, CON-09 PR pendente. Telemetria FR-04, T006 e T007 continuam abertas. Sem liberação de produção.

### T006 · revisão do Draft #186

Na [primeira execução](https://github.com/DesignArtWorks/FullStack/actions/runs/52321497759) de 9738c15, seis jobs passaram e o controle PowerShell interrompeu o job de segredos antes do Gitleaks. O gate obrigatório falhou. Duas atribuições do laboratório referenciavam o mesmo valor sintético gerado em memória. Wemerson autorizou a correção e a publicação no Draft nesta conversa. O laboratório passou a construir uma única configuração compartilhada pelos clientes, com JWT restrito ao Spring. Nenhuma regra ou exceção foi alterada.

Revalidação local com 29 testes Python, Compose e ensaio completo de réplicas aprovado, incluindo TLS, revogação, recuperação e contadores em production. O reCAPTCHA de produção segue na #185, filha da #99. Conferir o gate do novo SHA no PR antes de qualquer integração. T006 e T007 seguem abertas.

### FR-04 → SC-04 · validação antes da atualização do Draft #186

RED para ausência de contagem no Spring e no BFF. GREEN em PublicEndpointProtectionServiceTest, RedisFailurePolicyTest e redis-counter.spec.ts. Sem novo endpoint ou alteração de resposta pública. O OpenAPI manual e o contrato BFF de 503 foram mantidos.
Java 25, Maven integration clean package, 223 testes sem falhas, erros ou skips. Python 29. Node 26, build, typecheck e lint sem erros, 77 avisos. Dois casos Playwright de contrato e isolamento tiveram Failed to fetch na primeira tentativa. Reexecução integral sem retries passou 22/22. Trivy sem HIGH ou CRITICAL bloqueante nos quatro alvos. Ensaio descartável de réplicas aprovado com Swagger e OpenAPI local, prontidão 503, liveness 200, autenticação, TTL, recuperação e isolamento. Sem provisionamento ou envio ao Google.

Constitution Check antes do push. CON-01/02 mantêm serviços e adaptadores. CON-03/04 verificados em T004/T005 e repetidos. CON-05 dimensões fixas cobertas por testes. CON-06 erros e contratos preservados. CON-07 sem nova interface, revisão de experiência permanece humana. CON-08 aguarda execução remota. CON-09 Draft, sem integração ou release.

### T006 e T007 · evidências do código em Draft

- T006 → FR-04/05 → a379acd → [PR #186](https://github.com/DesignArtWorks/FullStack/pull/186) → [Monorepo CI](https://github.com/DesignArtWorks/FullStack/actions/runs/52324975995). Oito jobs SUCCESS, sem skips, inclusive CI / Required Gate. O aviso de rotação permanece. CON-08 com evidências de código. Conferir novamente o SHA de documentação antes de integrar.
- T007 → [registro confirmado na #99](https://github.com/DesignArtWorks/FullStack/issues/99#issuecomment-8159199474) com resultados, riscos e rollback. O aceite destas tarefas é documental e técnico na branch. CON-09 continua pendente de revisão e integração. Sem encerramento da #173, merge, AWS ou promoção. Homologação de rede, coleta, alarmes e failover gerenciado continuam em #33/#99.
