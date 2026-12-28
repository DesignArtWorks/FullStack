# Validação #143
- [x] T1 R3 teste negativo, validador e contrato.
- [x] T2 R1 Compose, modelo público, healthcheck e recriação.
- [x] T3 R2 Spring e Next reais, contadores com TTL e recuperação.
- [x] T4 Revisão H2 e publicação em Draft no PR #177.
T1–T3 implementadas em f39feb8dc0bde09d98d32e5cfab243b7ff30d2a4.

## Evidências locais
- T1. A regressão de CONFIGURED falhou com saída 2 antes da mudança. Após a correção, 27 testes passaram com `python3 -B -m unittest discover -s scripts/security -p 'test_*.py'`. O verificador offline mantém 6/18 pendentes (saída 3). Nenhum finding liberado.
- T2. Execute `scripts/security/test-redis-auth.sh` com Compose compatível com !override e a imagem redis:7.4-alpine disponível. O teste recusou senha ausente e confirmou NOAUTH e PONG autenticado em duas criações. A ACL fica em tmpfs. O teste de exposição de docker-compose.prod.yml passou.
- T3. Maven offline package passou com 123 testes sem skips. Ensaio complementar com PostgreSQL 17 temporário, Spring em Docker Java 25 e Next dev Node 26.13.1 em loopback. Readiness, Swagger, OpenAPI e sessão Next responderam 200. Com limite Spring 6, duas séries de 12 POST sintéticos em /api/bff/contact, uma antes e outra após recriar Redis na mesma porta. Cada série retornou seis 200 e seis 429. SCAN, GET e TTL no laboratório confirmaram um contador BFF com 12 e um público Spring com 10, ambos com expiração. Recursos removidos. O script T2 cobre somente o Redis.

## Risco e recuperação
A autenticação é reconstruída a cada início. A recriação perde contadores e locks efêmeros. Aguardar operações em curso antes da intervenção real. Restringir arquivos privados e acesso ao daemon, pois as variáveis dos consumidores são visíveis a operadores Docker. Evitar imprimir a configuração expandida. A #173 trata o fallback em memória separadamente. Se houver divergência, pausar tráfego, sincronizar novamente a credencial privada nos três serviços e revalidar os contadores antes de retomar. Nunca restaurar acesso anônimo. A execução real exige autorização própria e evidência na #143.

## Revisão do PR #177
- [x] T5 R4 Regressão de precedência e inicialização com arquivo sintético conflitante.
- [x] T6 R5 Teste de seleção do daemon e ensaio descartável.
T5 e T6 implementadas em 673a39cb817c910efca3d23c0c6a4653b491fe0b.

Ambas as regressões falharam antes das respectivas correções. Após os ajustes, Maven package com Java 25 passou com 124 testes sem skips, e a descoberta Python de scripts/security passou com 28 testes. Sintaxe do script validada por sh -n.

- T5. AuthServiceApplicationTest cobre prioridade de JVM e ambiente, valor vazio e fallback com aspas. Imagem local escala-backend:production com JAR recompilado e .env sintético conflitante montados somente para leitura. Readiness, Swagger, OpenAPI e sessão Next responderam 200. As duas séries de T3 repetiram os resultados de HTTP, contadores e TTL, inclusive após recriação do Redis.
- T6. test_redis_auth.py verificou o encaminhamento de host, configuração, TLS e agente SSH e a exclusão de variáveis da aplicação e Compose com CLI simulada. test-redis-auth.sh passou com DOCKER_HOST explícito no socket local e variáveis conflitantes sintéticas. Duas rodadas NOAUTH/PONG. Sem ensaio em daemon remoto real.

O ambiente explícito agora prevalece para todas as chaves lidas pelo inicializador. Em caso de divergência, verificar variáveis exportadas e opções JVM antes de restaurar configuração privada válida. Reverter por PR se necessário, mantendo a autenticação. O bloqueio de SCA da execução 52196789810 sobre jjwt-impl é independente destas alterações.

T5, complemento [R4 sobre duplicatas](https://github.com/DesignArtWorks/FullStack/pull/177#discussion_r5069416045). A regressão com duas ocorrências de FALLBACK reproduziu a escolha incorreta da primeira. O carregador agora captura os nomes das propriedades de JVM antes da leitura, mantendo a última ocorrência do arquivo apenas para chaves sem configuração explícita. Repetidos com sucesso os 124 testes Maven, 28 Python e as duas séries com Spring, Next e Redis descartável.

- [x] T7 R6 Conferir o delta do inventário, contrato offline e testes de segurança.

[Registro da ativação](https://github.com/DesignArtWorks/FullStack/issues/143#issuecomment-8136044626) após o merge do #177. Redis local com NOAUTH anônimo, PONG autenticado e incremento real dos dois contadores com TTL. CONFIGURED indica primeira ativação. Os 17 outros registros permaneceram idênticos. O verificador offline passou de seis para cinco pendências em 18 e manteve saída 3 com releases_findings=false. Testes Python de segurança 28/28. As cinco pendências externas impedem concluir T011. Se a evidência for invalidada, retornar o item a PENDING por PR e manter o Redis autenticado.
