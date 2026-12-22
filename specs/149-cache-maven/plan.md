# Plano #149

H1 · Pedido explícito de implementação local na branch fix/issue-149-cache-maven a partir de origin/develop 80a0d4c. H2 · Wemerson revisa diff e evidências antes da publicação. [Entrevista](interview.md).

Arquivos previstos em .github/workflows/backend-integration.yml, .github/actions/maven-cache, scripts/ci, docs/ci-gates.md e esta spec. Action local usa o SDK oficial @actions/cache via npm com lockfile para acessar o serviço do runner sem instalar action externa ou mudar permissões. Python padrão controla tentativas. Testar sinteticamente e executar comandos reais em checkout isolado.

## Constitution Check inicial

| ID | Resultado | Motivo |
| --- | --- | --- |
| CON-01 | N/A | Sem mudança de fonte de dados |
| CON-02 | PASS | SDK restrito à automação |
| CON-03 | N/A | Sem autenticação ou tenant do produto |
| CON-04 | N/A | Sem regra de negócio |
| CON-05 | PENDING | Codex verifica escopo do cache |
| CON-06 | N/A | Sem alteração de API |
| CON-07 | N/A | Sem UX |
| CON-08 | PENDING | Codex valida testes e comandos dos jobs |
| CON-09 | PENDING | Isolamento confirmado, revisão posterior de Wemerson |

Rollback por PR restaurando os passos anteriores e invalidando a chave do cache. Preservar gates, mesmo se o Central continuar indisponível.

## Constitution Check após validação local

| ID | Estado | Evidência |
| --- | --- | --- |
| CON-01 | N/A | Sem fronteiras de produto alteradas |
| CON-02 | PASS | Dependência isolada na action local com lockfile |
| CON-03 | N/A | Sem alteração de autorização ou tenant |
| CON-04 | N/A | Somente execução da CI |
| CON-05 | PASS local | T001 valida lista restrita sem settings ou dados de clientes |
| CON-06 | N/A | Nenhuma API ou imagem de runtime alterada |
| CON-07 | N/A | Sem interface ou promessa de produto |
| CON-08 | BLOCKED | [Ledger](tasks.md) registra testes aprovados e alerta do Tomcat na base. Acompanhar #147. |
| CON-09 | PENDING | Wemerson revisa H2. Revalidar no head antes de publicar e conferir cache remoto após abertura do PR. |
