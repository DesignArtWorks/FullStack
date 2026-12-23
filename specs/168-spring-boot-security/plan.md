# Plano da #168
[Requisitos](spec.md) · [Tarefas](tasks.md). H1 autorizado em PROV-01. Atualizar Backend/java-app1/demo/pom.xml a partir de 5f79f94. Retirar pins superados pelo BOM em Framework, Jackson, Netty e driver JDBC. Manter Tomcat corrigido na #147, pois o BOM traz 11.0.27. Não alterar a modularização legada. Validar o JAR e SBOM, testar em ambiente descartável. H2 com Wemerson antes de publicação. Em regressão suspender integração e corrigir em branch, sem publicar a versão vulnerável.
## Constitution Check inicial
CON-01 e CON-02 preservam Spring como autoridade e direção das dependências. CON-03 e CON-04 exigem regressões de autorização e domínio. CON-05 usa dados sintéticos. CON-06 preserva o contrato e exige Swagger. CON-07 N/A para UX, sem telas. CON-08 exige testes e SCA rastreados. CON-09 pendente de revisão humana, PR e CI. Repetir antes do PR.

## Constitution Check após validação local
CON-01 e CON-02 preservados pelo diff exclusivo do parent e gestão de versões. CON-03 e CON-04 verificados pelas suítes de autorização e domínio. CON-05 com dados sintéticos e ambiente descartado. CON-06 com Swagger e OpenAPI conferidos. CON-07 N/A, sem UX. CON-08 parcial, testes e SCA Java aprovados, três alertas altos no CMS. CON-09 pendente de H2 e de PR com CI. Revalidar antes da publicação.
