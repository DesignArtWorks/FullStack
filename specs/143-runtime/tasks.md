- [x] FR-01/02 → test_rotation.py, check_rotation.py, rotation-inventory.json.

## Evidência de primeira configuração

A adoção local do [PR #203](https://github.com/DesignArtWorks/FullStack/pull/203) da [#181](https://github.com/DesignArtWorks/FullStack/issues/181) criou um papel de execução distinto do proprietário. A validação antes da criação confirmou a ausência do papel. Na aplicação local, o Spring operou com o novo papel, sem superusuário, criação de banco ou de papéis e sem BYPASSRLS. O Flyway conservou a identidade de migração. A consulta sem escopo retornou zero usuários sob RLS. Health e login integrado passaram. Desenvolvimento local apenas. Sem rotação de credencial anterior ou comprovação de revogação externa.

- [x] RED. O teste específico retornou 2 em vez de 3 para o estado autorizado.
- [x] GREEN. 31 testes de scripts/security passaram, incluindo rejeição de CONFIGURED:#143 para postgres.runtime e de CONFIGURED:#181 para o proprietário.
- [x] Inventário e contrato offline. 19 itens, 5 PENDING e saída 3. T011 continua aberta na #143 antes do gate da #99. O verificador não acessa provedores.
- [ ] Google OAuth, Stripe API, segredo de assinatura do webhook Stripe e reCAPTCHA no Spring e no BFF exigem evidências do responsável. Verificar aliases no provedor antes de contar credenciais distintas. Nunca anexar valores.
- [x] Wemerson aprovou o envio em Draft, sem merge. Integração e liberação pendentes.
