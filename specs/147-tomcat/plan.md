# Plano da #147

H1 confirmado pelo pedido de atualização para 11.0.29. H2 após a validação local. Base origin/develop 80a0d4c, security/issue-147-tomcat em worktree separada. Apenas Backend/java-app1/demo/pom.xml e os quatro documentos desta pasta. Testes existentes com Surefire e perfil integration, Dockerfile de desenvolvimento, CycloneDX e Trivy conforme workflow. Sem regra de negócio nova.

## Constitution Check inicial

| ID | Estado | Fundamentação |
| --- | --- | --- |
| CON-01 | N/A | Sem mudança de fronteiras |
| CON-02 | PASS | Mesma dependência gerenciada |
| CON-03 | PENDING | Reexecutar integração de autorização |
| CON-04 | N/A | Sem política de negócio |
| CON-05 | PASS | Dados sintéticos isolados |
| CON-06 | PENDING | Verificar Swagger e health sem mudar API |
| CON-07 | N/A | Sem interface ou promessa comercial |
| CON-08 | PENDING | Codex executa testes e SCA |
| CON-09 | PENDING | Branch isolada, revisão posterior por Wemerson |

Risco de regressão HTTP. Interromper entrega, corrigir ou reverter o patch em branch revisada e revalidar sem publicar versão afetada.

## Constitution Check após validação local, antes de eventual PR

| ID | Estado | Evidência |
| --- | --- | --- |
| CON-01 | N/A | Nenhuma fronteira alterada |
| CON-02 | PASS | Apenas tomcat.version no POM |
| CON-03 | PASS | Perfil integration inclui autorização e isolamento, sem mudança de política |
| CON-04 | N/A | Sem regra funcional |
| CON-05 | PASS | Serviços descartáveis, sem material privado no diff |
| CON-06 | PASS | Health, Swagger e OpenAPI em T002 |
| CON-07 | N/A | Sem alteração visual |
| CON-08 | PASS local | [Resultados](tasks.md), sem lint independente configurado no POM |
| CON-09 | PENDING | H2, publicação, PR e checks do head pendentes. Wemerson coordena. Reavaliar antes de publicar. |
