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

- [ ] T007 FR-07 → conciliar #188, validar isolamento, testes, laboratório e CI.
