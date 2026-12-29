-- #181: Row Level Security. O backend informa o escopo a cada conexao emprestada do pool
-- (TenantAwareDataSource). Sem escopo, nenhuma linha de empresa e visivel.
--
-- RLS nao se aplica ao dono das tabelas, usado somente pelo Flyway. O usuario de execucao
-- nao pode ser dono nem superusuario, o que RuntimeDatabaseRoleVerifier confere na subida.

create or replace function app_current_tenant() returns uuid
    language sql stable parallel safe
    as $$ select nullif(current_setting('app.tenant_id', true), '')::uuid $$;

create or replace function app_is_global() returns boolean
    language sql stable parallel safe
    as $$ select coalesce(current_setting('app.tenant_scope', true), '') = 'global' $$;

-- Tabelas com empresa propria. "(select ...)" faz o PostgreSQL avaliar o escopo uma vez por consulta.
do $$
declare
    tenant_table text;
begin
    foreach tenant_table in array array[
        'absences', 'ai_usage_logs', 'audit_logs', 'employees', 'invoices', 'management_closure',
        'management_edges', 'manager_assignments', 'messages', 'operational_capacities', 'projects',
        'schedule_cycle_assignments', 'schedule_cycle_publication_items', 'schedule_cycle_publications',
        'schedule_cycles', 'schedule_holidays',
        'schedule_validation_acknowledgements', 'sectors', 'shift_swap_requests', 'subscriptions',
        'team_invitations', 'time_records', 'users', 'work_posts', 'work_shifts'
    ] loop
        execute format('alter table %I enable row level security', tenant_table);
        execute format(
            'create policy tenant_isolation on %I '
            'using ((select app_is_global()) or company_id = (select app_current_tenant())) '
            'with check ((select app_is_global()) or company_id = (select app_current_tenant()))',
            tenant_table);
    end loop;
end $$;

alter table companies enable row level security;
create policy tenant_isolation on companies
    using ((select app_is_global()) or id = (select app_current_tenant()))
    with check ((select app_is_global()) or id = (select app_current_tenant()));

-- Tabelas ligadas a empresa pelo usuario: a subconsulta ja passa pela politica de users.
alter table user_roles enable row level security;
create policy tenant_isolation on user_roles
    using ((select app_is_global()) or exists (select 1 from users u where u.id = user_id))
    with check ((select app_is_global()) or exists (select 1 from users u where u.id = user_id));

alter table learning_progress enable row level security;
create policy tenant_isolation on learning_progress
    using ((select app_is_global()) or exists (select 1 from users u where u.id = user_id))
    with check ((select app_is_global()) or exists (select 1 from users u where u.id = user_id));

-- Recuperacao de senha acontece antes de existir empresa autenticada.
alter table password_reset_tokens enable row level security;
create policy pre_tenant_only on password_reset_tokens
    using ((select app_is_global()))
    with check ((select app_is_global()));

-- O endereco e gravado antes do dono, por isso a insercao e livre e o acesso depende do vinculo.
alter table addresses enable row level security;
create policy address_insert on addresses for insert with check (true);
create policy address_select on addresses for select using ((select app_is_global())
    or exists (select 1 from users u where u.address_id = addresses.id)
    or exists (select 1 from companies c where c.address_id = addresses.id));
create policy address_update on addresses for update using ((select app_is_global())
    or exists (select 1 from users u where u.address_id = addresses.id)
    or exists (select 1 from companies c where c.address_id = addresses.id));
create policy address_delete on addresses for delete using ((select app_is_global())
    or exists (select 1 from users u where u.address_id = addresses.id)
    or exists (select 1 from companies c where c.address_id = addresses.id));
