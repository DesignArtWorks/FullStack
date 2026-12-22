# Ledger #147

T001 · FR-01 · POM, JAR e SBOM.

T002 · FR-02 · Maven e Docker.

T003 · FR-03 · SCA.

## Evidências de 22/12/2026 · commit de código a04f1621f6dfc026a7cdd0905fceba212f75f862

- T001 / SC-01 PASS. Base 80a0d4c com 11.0.25. JAR em target e SBOM CycloneDX conferidos por leitura de ZIP e JSON. tomcat-embed-core, tomcat-embed-el e tomcat-embed-websocket em 11.0.29. Log Docker confirma Apache Tomcat/11.0.29.
- T002 / SC-02 PASS. JDK 25, Maven Wrapper 3.8.7. `./mvnw -B -ntp clean package` passou com 123 testes. `./mvnw -B -Dapi.version=1.44 -Pintegration test` passou com 206 no total, incluindo 83 de integração com Testcontainers, zero falhas, erros ou skips. Download local bem-sucedido. A causa da falha de wget no runner da #146 permanece indeterminada.
- T002 / Docker. `docker build -t escala-147:dev -f Docker/develop/Dockerfile .` e execução no perfil development, rede descartável, PostgreSQL 17, Redis 7.4 e porta dinâmica no loopback. A primeira tentativa falhou por ausência de STRAPI_BASE_URL no ambiente de teste. Repetição com URL sintética, sem testar a integração externa com CMS. GET /actuator/health 200 UP, /swagger-ui/index.html 200 com marcação Swagger UI e /v3/api-docs 200 OpenAPI 3.0.3, 65 caminhos.
- T003 / SC-03 PASS local. Reproduzidos os [controles da CI](../../.github/workflows/backend-integration.yml) com Maven 3.9 em Docker, CycloneDX 2.9.1 makeAggregateBom incluindo testes e Trivy 0.74.0 por digest. HIGH/CRITICAL com exit-code 1 configurado. SBOM Java sem exceções, package-lock do CMS e pnpm-lock do frontend com política versionada. Três saídas 0, nenhum HIGH/CRITICAL reportado. Trivy advertiu sobre SBOM de terceiros e algoritmos de hash não suportados. A conferência direta do JAR complementa a SCA.
- H2 PENDING. Validação local não substitui CI. #147 permanece aberta, sem push, PR ou integração. [Plano e rollback](plan.md).
