- [x] T001 FR-01/02 → StatsSummaryHttpIntegrationTest, tratamento de erro e OpenAPI.

RED constatado na revisão da #181 e no teste HTTP de regressão com retorno 500 em vez de 400. GREEN com 306 testes na base 076ff54, sem skips, e onze cenários Docker de seed-profiles.py com PostgreSQL e Redis descartáveis. StatsSummaryHttpIntegrationTest verifica ausência, vazio, tipo, mês inválido, autenticação e isolamento. OpenAPI declara parâmetros inteiros obrigatórios e faixa do mês. A base de publicação incorpora #204, sem mudança nesses arquivos. Revalidar na CI antes de integrar.
