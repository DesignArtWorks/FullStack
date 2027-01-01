# Resumo do dashboard

[Origem](interview.md) · [Plano](plan.md) · [Tarefas](tasks.md)

FR-01. O BFF repassa ano e mês ao GET /api/v1/stats/summary do Spring. Requisição autenticada sem parâmetro obrigatório, com valor vazio ou de tipo inválido deve devolver 400 com ApiError e identificadores de correlação, sem ecoar entrada. Mês fora de 1 a 12 continua inválido. FR-02. Preservar 200 para o gestor autorizado, isolamento da empresa e exigência de login. Consulta sem mutação.
