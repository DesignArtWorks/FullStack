# #168 · Spring Boot e autorização
Filha da [#99](https://github.com/DesignArtWorks/FullStack/issues/99). [Origem](interview.md) e [aviso do Spring](https://spring.io/security/cve-2026-59414/). O operador precisa eliminar a versão afetada detectada na SCA do #167.
- FR-01 / SC-01 — parent, módulo spring-boot-security no JAR e grafo em 4.1.3. Manter Java 25 e Tomcat pelo menos 11.0.29.
- FR-02 / SC-02 — preservar autorização, limites de tenant e contratos. Testes unitários e de integração, Docker com saúde UP, Swagger e JSON OpenAPI válidos.
- FR-03 / SC-03 — SCA HIGH/CRITICAL sem novas exceções. Evidência sanitizada e comunicação no Slack. Sem deploy ou merge.
