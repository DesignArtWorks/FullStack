# Evidências da #168 · 23/12/2026

[Escopo](spec.md) · [Decisões](interview.md) · [Plano](plan.md) · [SCA inicial do PR #167](https://github.com/DesignArtWorks/FullStack/actions/runs/51248778227/job/158302752348).

- [x] T001 / FR-01 · O POM do backend usa spring-boot-starter-security e o parent gerencia spring-boot-security. O SBOM da base 5f79f94 reproduziu CVE-2026-59414 em 4.1.0. Depois da atualização do parent, SBOM e BOOT-INF/lib do JAR confirmam 4.1.3, Framework 7.0.11, Security 7.1.3 e Tomcat 11.0.29. O BOM também resolve Jackson 2.21.8 e 3.1.8, Netty 4.2.20.Final e PostgreSQL JDBC 42.7.14. Nenhum contrato foi alterado.
- [x] T002 / FR-02 · Java 25.0.5.1 e Maven 3.10.0. `mvn -B -ntp package` passou com 123 testes. `mvn -B -ntp -Dapi.version=1.44 -Pintegration test` passou com 206 no total. check-integration-reports.py confirmou 83 de integração em 20 suítes, sem falhas, erros ou pulos. Oito testes do validador passaram.
- [x] T002 / Docker · Build com Docker/develop/Dockerfile. Executado o JAR empacotado via java -jar nessa imagem, em vez do comando Maven padrão. Rede interna descartável, PostgreSQL 17 e Redis 7.4 isolados, perfil development, URL de CMS sintética. Saúde UP, Swagger UI e OpenAPI 3.0.3 com 87 caminhos retornaram 200. Métricas sem login retornaram 401. Sem teste de exploração ou chamada externa ao CMS.
- [x] T003 / FR-03 · CycloneDX 2.9.1 makeAggregateBom com includeTestScope=true e Trivy 0.74.0 por digest da CI, mesma base de 23/12, HIGH e CRITICAL com exit-code 1. Java sem exceções passou de um crítico a zero. Avisos sobre SBOM de terceiros e hashes não suportados persistem. A inspeção do JAR complementou a verificação. Frontend e ação maven-cache passaram com a política versionada.
- [ ] SC-03 global bloqueado. O lockfile intacto do CMS tem três HIGH segundo o Trivy. Axios 1.20.0 (CVE-2026-139876, correção indicada 1.21.0) e domutils 2.8.0 (CVE-2026-145164 e CVE-2026-145165, correção indicada 4.1.0). Avaliar compatibilidade em escopo separado. Não houve supressão nova.

## Identificação dos artefatos
SHA-256 dos arquivos lidos. Os SBOMs foram gerados localmente e não são versionados.
- `before/bom.json` · `ca49facc0934f187c3682e76f7d3518d412a8e30f5c58c6681acce6f32f9c5e9`
- `after/bom.json` · `04d96e6a321db37f78253c80a3ed7c06ec0ebef4f9883dd8b997ae3e9da195bf`
- `Backend/java-app1/demo/pom.xml` · `ab99b6074416f23ab45c433de62c8e68df5a5b0dbafdd9351bf44a795a65018c`
- `Backend/java-app1/demo/target/auth-service-0.0.1-SNAPSHOT.jar` · `75ae198d1509c80bb9237b6213a494fe2c20af870be2ef5cc09bb675ec649931`
- `Backend/cms-strapi/package-lock.json` · `fbac24df8c67fc49366a04dc55899941a89f57d561d9aa42950b1db59046dfb6`
- `Frontend/web-app3/escala/pnpm-lock.yaml` · `22e8de7634024fc9883be31b71f66e38a642d26f901b72da699469820ec7dc77`
- `.github/actions/maven-cache/package-lock.json` · `5a84072226c16c98a0fd1d1cf5b7c1ae465cfcb8c1ddca895640595083f2a742`

## Revisão local
Commit local c3d40e8eac699f3d3c3c8ad2472082e6e13208bd em security/issue-168-spring-boot. Sem push, PR da correção, merge ou deploy. #167 preservado em Draft. A versão corrigida precisa chegar à base por PR antes da revalidação do #167.

Comunicação de 23/12 autorizada por Wemerson em conversa e publicada em [desenvolvimento](https://escalagestode-c0g7716.slack.com/archives/C0BSTD919AP/p1798001348374979), [incidentes](https://escalagestode-c0g7716.slack.com/archives/C0BSZKUD7GA/p1798001334277309) e [produto](https://escalagestode-c0g7716.slack.com/archives/C0BSVKPFLAZ/p1798001351630549).
