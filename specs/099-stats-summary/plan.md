# Plano e Constitution Check inicial

Escopo aprovado na solicitação de correção. Reproduzir por HTTP real, revisar ApiExceptionHandler e OpenApiController e verificar o BFF. CON-01/02 Spring responde pelo contrato, sem regra de domínio no controller. CON-03/04 autenticação e datas exigem testes. CON-05 resposta sanitizada. CON-06 OpenAPI manual. CON-07 sem alteração visual. CON-08 RED e GREEN pendentes. CON-09 revisão após correção, sem integração autorizada. Reversão por PR.

CON-01/02 mantidos. CON-03/04 atendidos por teste HTTP com duas empresas e requisição sem sessão. CON-05/06 tratamento compartilhado de parâmetros Spring ausentes ou de tipo incompatível, sem ecoar valores. A mudança beneficia também outros endpoints que passam pelo mesmo handler. O BFF mantém o status do Spring. CON-07 sem mudança de tela. CON-08 resultados no ledger. CON-09 H2 aprovado para Draft por Wemerson, sem merge.
