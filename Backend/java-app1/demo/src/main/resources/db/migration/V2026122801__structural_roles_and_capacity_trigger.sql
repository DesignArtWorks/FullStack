-- Structural data only. Never grant a role or create a tenant during migration.
insert into roles (id, name)
select gen_random_uuid(), role_name
from (values ('ADMIN'), ('MANAGER'), ('USER'), ('OWNER'), ('LEAD'), ('MARKETING'),
             ('MANAGER_DIRETOR'), ('MANAGER_GERENTE'), ('MANAGER_COORDENADOR'),
             ('MANAGER_SUPERVISOR')) as catalog(role_name)
on conflict (name) do nothing;

-- Previously installed by DataInitializer. PostgreSQL uses UUID for sectors.
create or replace function tg_validate_operational_capacity()
returns trigger language plpgsql as $$
declare
    candidate work_shifts%rowtype;
    v_sector_id employees.sector_id%type;
    v_company_id employees.company_id%type;
    v_min_required integer;
    v_current_active bigint;
begin
    if tg_op = 'DELETE' then
        candidate := old;
    else
        candidate := new;
    end if;
    select sector_id, company_id into v_sector_id, v_company_id
    from employees where id = candidate.employee_id;

    select min_employees_required into v_min_required
    from operational_capacities
    where company_id = v_company_id
      and target_type = 'SECTOR' and target_id = v_sector_id
      and day_of_week = extract(isodow from candidate.shift_date)
      and start_time <= candidate.start_time and end_time >= candidate.end_time;

    if v_min_required is not null then
        select count(*) into v_current_active
        from work_shifts ws join employees e on ws.employee_id = e.id
        where e.company_id = v_company_id and e.sector_id = v_sector_id
          and ws.shift_date = candidate.shift_date and ws.status = 'SCHEDULED' and ws.id <> old.id;

        if v_current_active < v_min_required then
            raise exception 'Capacidade minima operacional do setor insuficiente';
        end if;
    end if;
    return candidate;
end;
$$;

-- Preserve the existing BEFORE timing and exclusion of the original shift.
create or replace trigger trg_check_operational_capacity
before update or delete on work_shifts
for each row
execute function tg_validate_operational_capacity();
