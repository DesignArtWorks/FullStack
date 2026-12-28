# #188 · Inicialização segura

[Entrevista](interview.md) · [Plano](plan.md) · [Tarefas](tasks.md)

- FR-01. Apenas o único perfil ativo development com application.seed.enabled=true admite seed. Omissão, perfis mistos, teste, homologação e produção não admitem essa operação.
- FR-02. Preservar a estrutura em banco novo ou existente sem criar empresas, usuários, vínculos ou credenciais padrão. Preservar IDs de papéis e garantir o gatilho operacional independentemente da demonstração.
- FR-03. Criação local idempotente sem sobrepor contas preexistentes, sem persistir credenciais em claro ou imprimi-las. Não sanear automaticamente nenhuma base existente.
- FR-04. Validar Compose e boot real em Docker descartável com PostgreSQL, Redis, readiness, Swagger/OpenAPI e produção restrita. Nenhuma mudança de API.
- FR-05. O administrador global da aplicação corresponde a SYSTEM_ADMIN, reconhecido por TenantContext. Não atribuí-lo por seed, migração ou privilégio no PostgreSQL. Preservar uma identidade administrativa preexistente. Fora de development exclusivo, impedir a inicialização ao reconhecer contas legadas pelo slug reservado e e-mail da demonstração. Não registrar dados pessoais nem apagar contas.
- FR-06. Validar apenas a perda de cobertura SCHEDULED na empresa, setor, data e janela de origem. Considerar cada regra ativa aplicável. Preservar edições e trocas que mantêm a cobertura, inclusive no mínimo. Ignorar alterações de linhas que não contavam. Origens no PR #201, comentários 5077744240, 5077744261 e 5077744272.
