# [#149](https://github.com/DesignArtWorks/FullStack/issues/149) · Resiliência da CI Maven

US1 · Como mantenedor da #99, quero reduzir downloads nos jobs de build, integração e SCA e diferenciar indisponibilidade de falha real. [Origem](interview.md).

- FR-01 / PROV-001–002 / SC-01. Cache isolado por job e entradas do build. Apenas repositório Maven e distribuição do Wrapper. Falha do cache permite execução fria, nunca dispensa Maven.
- FR-02 / PROV-001 / SC-02. No máximo três execuções, com espera crescente para 429 do Central ou falha identificada ao obter a distribuição. Propagar erro persistente. Falhas de código, testes, Docker e scanners não devem ser repetidas.
- FR-03 / PROV-003 / SC-03. Preservar nomes, permissões, validação dos relatórios, política SCA e Required Gate. Sem contrato de produto, PII, tenant ou mudança no backend.
