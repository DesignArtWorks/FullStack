-- Executado pelo Flyway ao fim de toda migracao: o usuario de execucao le e grava dados,
-- mas nao altera schema, nao usa TRUNCATE e nao toca no historico do Flyway.
do $$
declare
    runtime_role constant name := '${runtime_role}';
begin
    -- O dono nao pode perder o proprio acesso ao historico. O backend recusa esse usuario na subida.
    if runtime_role = current_user then
        return;
    end if;
    execute format('grant usage on schema public to %I', runtime_role);
    execute format('grant select, insert, update, delete on all tables in schema public to %I', runtime_role);
    execute format('grant usage, select on all sequences in schema public to %I', runtime_role);
    execute format('revoke all on table flyway_schema_history from %I', runtime_role);
end $$;
