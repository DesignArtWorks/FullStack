# Tarefas — #181

- [x] T001 · FR-01. Teste HTTP em PostgreSQL real, com falha antes da correção.
- [x] H1 · Wemerson aprovou filtro, empresa em turnos e trocas e RLS (28/12/2026).
- [x] T002 · FR-01, FR-05. Escopo por sessão Hibernate.
- [x] T003 · FR-02, FR-06. `V2026122854` e entidades.
- [x] T004 · FR-03, FR-04. `V2026122855`, usuário de execução e verificação na subida.
- [x] T005 · FR-01 a FR-06. Suíte completa e ensaio de atualização de um banco local anterior.
- [x] H2 · Wemerson revisou o diff e autorizou o envio (28/12/2026).
- [ ] T006 · Envio da branch, PR para `develop` e CI.

| Requisito | Verificação |
| --- | --- |
| FR-01, FR-05 | `TenantFilterHttpIntegrationTest`, `CrossTenantIsolationMatrixIntegrationTest` |
| FR-02, FR-03, FR-04 | `TenantRowLevelSecurityIntegrationTest` |
| FR-06 | `TenantCompanyMigrationIntegrationTest` |

## Evidência local, 28/12/2026

- Maven em Java 25 com perfil `integration`: 241 testes, sem falhas, erros ou ignorados.
- Banco criado pela versão 2cb6388 e atualizado pelo roteiro da ADR-010: migrações aplicadas, turno preenchido, health, Swagger e OpenAPI 200, login e consulta de funcionários e escalas 200. O backend rodou com `spring-boot:run` na imagem base oficial `maven:3.9-eclipse-temurin-25`, sem construir a imagem do projeto.
- Backend recusou subir com o dono das tabelas.
- 29 testes Python de segurança e verificação do Compose de produção aprovados.
- Repetição sobre `develop` 9e7e99d: 260 testes, 30 deles de isolamento. Dois casos de `PlanStateFreshnessIntegrationTest` falharam porque o auxiliar gravava em outra thread, sem empresa; o auxiliar passou a usar a conexão do dono e a classe foi aprovada na nova execução.
- Laboratório `scripts/security/redis-replicas.py` ajustado para o usuário de execução separado e aprovado nos oito blocos, com duas réplicas de Spring e duas de Next.
- Após o merge da #184 (697df17), migrações renumeradas para `V2026122852` e `V2026122853`, com vínculos e RLS das publicações de ciclo: 288 testes, sem falhas. Um banco local que aplicou `V2026122801` ou `V2026122802` desta branch precisa ser restaurado do `pg_dump` ou recriado.

Pendências: rotação da credencial `postgres.runtime` no inventário e medição de desempenho.

- [x] T007 FR-07 → conciliar #188, validar isolamento, testes, laboratório e CI.

### T007 · FR-07 · 596cb29

- Atualização da branch do [PR #203](https://github.com/DesignArtWorks/FullStack/pull/203) com develop 0697f81. Preservada V2026122852 da #188. As duas migrações inéditas da #181 passaram para V2026122854 e V2026122855. Versões experimentais anteriores exigem conferência do histórico antes de aplicar a mudança.
- RED em PostgreSQL real. TenantRowLevelSecurityIntegrationTest.startupGuardSeesDemoWithoutLeakingSystemScope demonstrou que o guard original não rejeitava a base com conta reservada sob RLS. GREEN após limitar o acesso de sistema ao bloco de verificação e abrir o escopo do seed antes da transação. Consulta sem identidade volta a zero linhas após erro e a empresa autenticada só acessa suas linhas.
- StructuralSeedMigrationIntegrationTest aplica as migrações após V2026122852 sobre dados existentes. CapacityTriggerIntegrationTest valida vínculos com empresa e preservação das regras de cobertura. Maven Java 25 com perfil integration e clean package aprovou 304 testes sem falhas, erros ou skips. Passaram também 30 testes Python e check_compose_exposure.py.
- Onze cenários de scripts/security/seed-profiles.py em PostgreSQL 17 e Redis TLS descartáveis, com Spring em Docker e papéis separados. Health, Swagger e OpenAPI conforme o perfil. RLS ativo em users e companies, zero usuários visíveis sem escopo, seed idempotente e rejeição de bases com demonstração em homolog e production. Gitleaks histórico sem novas exceções. CI vinculada ao PR, integração pendente.
