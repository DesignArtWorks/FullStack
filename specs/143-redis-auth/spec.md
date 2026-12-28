# #143 • Primeira configuração Redis
[Decisões](interview.md) e [contrato FR-007](../106-secret-scanner-pilot/contracts/local-validation.md).
- R1 Operador local fornece credencial privada ao Compose de desenvolvimento. Recusar ausência e acesso anônimo, publicar só em loopback e manter autenticação após recriação.
- R2 Spring e Next BFF devem usar o mesmo Redis. Provar contadores e TTL com tráfego sintético e recuperação. A política de indisponibilidade pertence à #173.
- R3 CONFIGURED com referência positiva documenta exclusivamente a primeira configuração de redis.password. Ensaio mantém PENDING no inventário real. Revisão humana da evidência obrigatória.
