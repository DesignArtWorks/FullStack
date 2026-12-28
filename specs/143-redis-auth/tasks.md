# Validação #143
- [x] T1 R3 teste negativo, validador e contrato.
- [x] T2 R1 Compose, modelo público, healthcheck e recriação.
- [x] T3 R2 Spring e Next reais, contadores com TTL e recuperação.
- [ ] T4 Revisão H2 e autorização de publicação.
T1–T3 implementadas em f39feb8dc0bde09d98d32e5cfab243b7ff30d2a4.

## Evidências locais
- T1. A regressão de CONFIGURED falhou com saída 2 antes da mudança. Após a correção, 27 testes passaram com `python3 -B -m unittest discover -s scripts/security -p 'test_*.py'`. O verificador offline mantém 6/18 pendentes (saída 3). Nenhum finding liberado.
- T2. Execute `scripts/security/test-redis-auth.sh` com Compose compatível com !override e a imagem redis:7.4-alpine disponível. O teste recusou senha ausente e confirmou NOAUTH e PONG autenticado em duas criações. A ACL fica em tmpfs. O teste de exposição de docker-compose.prod.yml passou.
- T3. Maven offline package passou com 123 testes sem skips. Ensaio complementar com PostgreSQL 17 temporário, Spring em Docker Java 25 e Next dev Node 26.13.1 em loopback. Readiness, Swagger, OpenAPI e sessão Next responderam 200. Com limite Spring 6, duas séries de 12 POST sintéticos em /api/bff/contact, uma antes e outra após recriar Redis na mesma porta. Cada série retornou seis 200 e seis 429. SCAN, GET e TTL no laboratório confirmaram um contador BFF com 12 e um público Spring com 10, ambos com expiração. Recursos removidos. O script T2 cobre somente o Redis.

## Risco e recuperação
A autenticação é reconstruída a cada início. A recriação perde contadores e locks efêmeros. Aguardar operações em curso antes da intervenção real. Restringir arquivos privados e acesso ao daemon, pois as variáveis dos consumidores são visíveis a operadores Docker. Evitar imprimir a configuração expandida. A #173 trata o fallback em memória separadamente. Se houver divergência, pausar tráfego, sincronizar novamente a credencial privada nos três serviços e revalidar os contadores antes de retomar. Nunca restaurar acesso anônimo. A execução real exige autorização própria e evidência na #143.
