# #143 • Primeira configuração Redis
[Decisões](interview.md) e [contrato FR-007](../106-secret-scanner-pilot/contracts/local-validation.md).
- R1 Operador local fornece credencial privada ao Compose de desenvolvimento. Recusar ausência e acesso anônimo, publicar só em loopback e manter autenticação após recriação.
- R2 Spring e Next BFF devem usar o mesmo Redis. Provar contadores e TTL com tráfego sintético e recuperação. A política de indisponibilidade pertence à #173.
- R3 CONFIGURED com referência positiva documenta exclusivamente a primeira configuração de redis.password. Ensaio mantém PENDING no inventário real. Revisão humana da evidência obrigatória.

- R4 [Spring local](https://github.com/DesignArtWorks/FullStack/pull/177#discussion_r5069373821). O operador pode definir configuração explícita via JVM ou ambiente, inclusive valor vazio, sem sobrescrita pelo arquivo local. Preservar leitura de valores entre aspas quando ausentes.
- R5 [Docker](https://github.com/DesignArtWorks/FullStack/pull/177#discussion_r5069373828). Usar o mesmo daemon na criação, verificação e remoção. Isolar variáveis da aplicação e do projeto Compose.

- R6 Após [ativação local comprovada](https://github.com/DesignArtWorks/FullStack/issues/143#issuecomment-8136044626), registrar CONFIGURED para redis.password com referência à #143. Preservar os demais 17 registros e o bloqueio T011.
