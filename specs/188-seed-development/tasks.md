# Ledger da #188

[Especificação](spec.md) · [Plano e Constitution Check](plan.md)

- [x] T001 FR-01 → teste de registro do runner e matriz de perfis.
- [x] T002 FR-02 → Flyway, banco novo e atualização de base existente.
- [x] T003 FR-03 → seed local, segurança e reinício.
- [x] T004 FR-04 → suíte, Docker, Compose e scanners locais.
- [x] H2 aprovado por Wemerson para publicar os dois commits iniciais no [Draft #201](https://github.com/DesignArtWorks/FullStack/pull/201). [CI inicial](https://github.com/DesignArtWorks/FullStack/actions/runs/52364403373) aprovada, Bugbot com três apontamentos. Sem autorização de merge.
- [x] T005 FR-05 → DemoAccountGuard e fixture SYSTEM_ADMIN separada em seed-profiles.py.

Implementação e testes T001–T005 no commit 00f488fad2f28635206077b85f63c21dc7c6d353. Documentação inicial e89f737. PR #201.

- T001. DataInitializerTest reproduziu duas falhas no código anterior. Matriz passou com a condição de perfil exclusivo e opt-in. Corrigida falta de TransactionTemplate no contexto do teste.
- T002. StructuralSeedMigrationIntegrationTest em PostgreSQL 16 preservou IDs, impediu exclusão abaixo da capacidade e confirmou migração repetida sem alteração. PostgreSQL 17 vazio em Docker iniciou com dez papéis, um gatilho e zero contas, vínculos, funcionários ou empresas.
- T003 e T005. Executado `python3 -Bu scripts/security/seed-profiles.py` com Redis TLS, JAR em Java 25 e PostgreSQL descartáveis. O primeiro boot com usuário restrito expirou. Ao preparar pgcrypto pelo operador antes do Flyway, os 11 cenários de boot passaram. Produção com flag omitida e ligada, homologação, perfil ausente e misto com flag ligada, development sem flag, produção com administrador sintético, dois boots locais explícitos e duas recusas com DEMO_ACCOUNT_PRESENT. Seis usuários locais, um funcionário, administrador global preexistente preservado, sem mudança de hashes ou IDs ao reiniciar. Health, liveness, readiness e Swagger/OpenAPI verificados nos boots bem-sucedidos, com documentação restrita em produção.
- T004. `mvn -o -B -Dapi.version=1.44 -Pintegration clean package` passou com 226 testes sem skips. 30 testes Python de segurança passaram. check_compose_exposure.py e git diff --check passaram. Trivy sem HIGH/CRITICAL nos quatro alvos. Gitleaks histórico e quatro regras de segredos versionados passaram localmente, estas reproduzidas em Python por ausência de pwsh. Sem exceção nova. CI inicial aprovada.

Risco residual de bases copiadas com identificadores alterados e de função legada sob outro proprietário. Revisar antes da migração. Recuperação conforme plan.md. Nenhuma conta real criada nem modificada.
- [x] T006 FR-06 → reproduzir os três apontamentos em PostgreSQL, corrigir migração e repetir os gates.

### T006 · FR-06 · cc374f2

- [5077744240](https://github.com/DesignArtWorks/FullStack/pull/201#discussion_r5077744240) → edição no limite, troca no setor, mudança de setor/data/janela, cancelamento e recuperação de déficit.
- [5077744261](https://github.com/DesignArtWorks/FullStack/pull/201#discussion_r5077744261) → ignorar regra inativa e aplicar todas as regras ativas, inclusive com mínimos diferentes.
- [5077744272](https://github.com/DesignArtWorks/FullStack/pull/201#discussion_r5077744272) → edição e exclusão de CANCELLED, WORKED e ABSENT sem perda de cobertura.

A primeira execução de CapacityTriggerIntegrationTest reproduziu os sete casos iniciais no gatilho anterior (uma falha e seis erros). Após o ajuste em V2026122801, nove casos passaram, incluindo isolamento por empresa e janela e recuperação de cobertura. A suíte Maven com Java 25 e perfil integration passou com 235 testes sem skips, incluindo StructuralSeedMigrationIntegrationTest. Os dez testes das duas classes passaram também em cópia descartável combinada com develop 9e7e99d. Os 30 testes Python e check_compose_exposure.py passaram. Sem mudanças em serviços locais. O provisionamento separado está na [#202](https://github.com/DesignArtWorks/FullStack/issues/202), filha da #99.

O ensaio seed-profiles.py repetiu os onze cenários Docker de T003 e T005 com sucesso, incluindo health e Swagger/OpenAPI. A validação remota da revisão e o aceite do PR continuam separados.
- [x] T007 FR-07 → validar reconciliação com #199 e duas regressões de janela, registrar testes locais do Draft.

### T007 · FR-07 · fea324c7b0bbbb0d24de3619c8ad3aaa2da65acc

A atualização da branch do PR #201 com develop 697df17 reproduziu 2 falhas em 10 testes antes da correção. A troca de janela e a cobertura indevida por turno de outro horário passaram após V2026122852. Nenhuma modificação em V2026122850 ou V2026122851.

- 27 testes focados com PostgreSQL 16, incluindo publicação por HTTP, substituição no commit, rollback, isolamento e janelas sobrepostas. Validado upgrade até V2026122851 seguido por uma única migração, reexecução sem mudanças e gatilho único adiado.
- Maven Java 25 com perfil integration e clean package passou com 284 testes, zero falhas, erros ou skips. Os 27 testes focados fazem parte do total.
- 30 testes Python e check_compose_exposure.py aprovados. Onze cenários de seed-profiles.py em Docker com PostgreSQL 17 e Redis TLS passaram incluindo banco vazio, reinícios, rejeição de demonstração fora de development e health/Swagger/OpenAPI.
- CI remota vinculada ao [PR #201](https://github.com/DesignArtWorks/FullStack/pull/201/checks). A revisão e a integração em develop continuam pendentes. Riscos e recuperação em docs/ambientes.md e plan.md.
