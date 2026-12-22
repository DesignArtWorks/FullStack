# [#147](https://github.com/DesignArtWorks/FullStack/issues/147) · Tomcat embarcado

US1 · P0 da #99. A equipe precisa eliminar o bloqueio da SCA na dependência do backend sem alterar contratos ou isolamento. [Origem](interview.md).

- FR-01 / PROV-001 / SC-01. Fixar 11.0.29 e confirmar módulos embarcados no JAR e no SBOM.
- FR-02 / PROV-002 / SC-02. Build e testes Java 25 incluindo integração sem falhas. Validar health UP, Swagger e OpenAPI em Docker descartável.
- FR-03 / PROV-002 / SC-03. Aplicar SCA da CI com escopo de teste e sem nova exceção. Erro ou achado bloqueante impede avanço.
- RN-01 / PROV-003. Sem bypass, merge ou interferência nos serviços locais.
