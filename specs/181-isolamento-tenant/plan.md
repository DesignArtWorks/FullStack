# Plano — #181

Base `develop` 64235ef. Problema, alternativas, riscos, segurança e reversão: [ADR-010](../../docs/adr-010-rls-isolamento-tenant.md).

Dívida existente: os services continuam consultando repositories JPA diretamente. A mudança fica em `security` e `config`, sem regra nova no domínio.

## Constitution Check

- CON-01 PASS. PostgreSQL e Spring mantêm suas fronteiras.
- CON-02 PASS. Infraestrutura sem dependência nova; migração hexagonal não é alegada.
- CON-03 PASS local. Testes de leitura, escrita, associação e identidade ausente.
- CON-04 PASS local. Regras de escala e troca sem mudança.
- CON-05 PASS local. Flyway, `validate`, dados sintéticos e totais sem identificadores.
- CON-06 PASS. Sem mudança REST.
- CON-07 N/A. Sem interface.
- CON-08 PASS local. Evidências em [tarefas](tasks.md).
- CON-09 PENDING. H2 aprovado; faltam CI e merge.

## Atualização após #201
Reaplicar CON-01 a CON-09 do plano. Alterar somente inicialização, versões inéditas de tenant, testes e laboratório. Validar CON-03/04/05/08 por PostgreSQL descartável com papel restrito, upgrade de develop, preservação do gatilho de capacidade e ausência de vazamento de escopo. CON-09 permanece pendente de revisão. Sem mudança de contrato ou interface.

## Revisão antes de atualizar o PR #203

- CON-01 e CON-02 PASS. Escopo de inicialização na configuração Spring, sem dependências adicionais.
- CON-03 e CON-04 PASS local. O guard e o seed usam escopo explícito. Testes PostgreSQL confirmam o encerramento do escopo e a cobertura operacional.
- CON-05 PASS local. Upgrade de V2026122852 preserva identificadores e preenche a empresa. Testes negativos mantêm a recusa de vínculos ambíguos.
- CON-06 e CON-07 sem mudança de contrato ou tela.
- CON-08 evidências locais em tasks.md e checks remotos do PR #203.
- CON-09 integração pendente. Somente a branch do PR recebe develop 0697f81. Recuperação conforme ADR-010. Separar a credencial de execução antes de adotar o novo esquema.
