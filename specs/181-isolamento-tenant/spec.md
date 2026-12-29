# Especificação — #181 Isolamento entre empresas

[Dossiê](interview.md) · [Plano](plan.md) · [Tarefas](tasks.md) · [ADR-010](../../docs/adr-010-rls-isolamento-tenant.md)

- **FR-01** Consulta sem `companyId`, por lista ou por ID, dentro ou fora de transação, devolve só dados da empresa autenticada.
- **FR-02** Turnos, trocas, ausências e ciências gravam empresa obrigatória e o banco recusa relações entre empresas.
- **FR-03** SQL nativo respeita a empresa; sem identidade nem acesso de sistema, nada é visível.
- **FR-04** O usuário de execução não altera esquema nem políticas, e o backend recusa subir com um que ignore RLS.
- **FR-05** Login, webhook, administração global e unicidade de e-mail mantêm o comportamento.
- **FR-06** A migração preenche registros existentes e para sem alterar dados se houver ambiguidade.

Fora do escopo: contratos REST, regra de capacidade mínima (#199) e publicação do ciclo (#184).

- **FR-07** Preservar as garantias da #188 sob RLS. Guard detecta contas legadas mesmo sem usuário autenticado. Seed permanece transacional e exclusivo de development com opt-in. O acesso de sistema deve terminar mesmo em erro. Atualizar bancos de develop sem reescrever V2026122852.
