# Ledger da #188

[Especificação](spec.md) · [Plano e Constitution Check](plan.md)

- [x] T001 FR-01 → teste de registro do runner e matriz de perfis.
- [x] T002 FR-02 → Flyway, banco novo e atualização de base existente.
- [x] T003 FR-03 → seed local, segurança e reinício.
- [x] T004 FR-04 → suíte, Docker, Compose e scanners locais.
- [ ] H2 → revisão humana e autorização de publicação. PR, CI e evidências na #99 pendentes.
- [x] T005 FR-05 → DemoAccountGuard e fixture SYSTEM_ADMIN separada em seed-profiles.py.

Implementação e testes T001–T005 no commit 00f488fad2f28635206077b85f63c21dc7c6d353. Validação local, sem PR.

- T001. DataInitializerTest reproduziu duas falhas no código anterior. Matriz passou com a condição de perfil exclusivo e opt-in. Corrigida falta de TransactionTemplate no contexto do teste.
- T002. StructuralSeedMigrationIntegrationTest em PostgreSQL 16 preservou IDs, impediu exclusão abaixo da capacidade e confirmou migração repetida sem alteração. PostgreSQL 17 vazio em Docker iniciou com dez papéis, um gatilho e zero contas, vínculos, funcionários ou empresas.
- T003 e T005. Executado `python3 -Bu scripts/security/seed-profiles.py` com Redis TLS, JAR em Java 25 e PostgreSQL descartáveis. O primeiro boot com usuário restrito expirou. Ao preparar pgcrypto pelo operador antes do Flyway, os 11 cenários de boot passaram. Produção com flag omitida e ligada, homologação, perfil ausente e misto com flag ligada, development sem flag, produção com administrador sintético, dois boots locais explícitos e duas recusas com DEMO_ACCOUNT_PRESENT. Seis usuários locais, um funcionário, administrador global preexistente preservado, sem mudança de hashes ou IDs ao reiniciar. Health, liveness, readiness e Swagger/OpenAPI verificados nos boots bem-sucedidos, com documentação restrita em produção.
- T004. `mvn -o -B -Dapi.version=1.44 -Pintegration clean package` passou com 226 testes sem skips. 30 testes Python de segurança passaram. check_compose_exposure.py e git diff --check passaram. Trivy sem HIGH/CRITICAL nos quatro alvos. Gitleaks histórico e quatro regras de segredos versionados passaram localmente, estas reproduzidas em Python por ausência de pwsh. Sem exceção nova. CI oficial pendente.

Risco residual de bases copiadas com identificadores alterados e de função legada sob outro proprietário. Revisar antes da migração. Recuperação conforme plan.md. Nenhuma conta real criada nem modificada.
