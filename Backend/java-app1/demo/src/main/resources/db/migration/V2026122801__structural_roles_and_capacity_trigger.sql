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
    source_employee record;
    capacity record;
begin
    select company_id, sector_id into source_employee
    from employees where id = old.employee_id;

    -- Only the original sector can lose coverage. Evaluate every active window
    -- containing the old shift, even when several rules overlap.
    for capacity in
        select start_time, end_time, min_employees_required
        from operational_capacities
        where active and company_id = source_employee.company_id
          and target_type = 'SECTOR' and target_id = source_employee.sector_id
          and day_of_week = extract(isodow from old.shift_date)
          and start_time <= old.start_time and end_time >= old.end_time
    loop
        -- A retained contribution must not be rejected even if the sector
        -- was already below its minimum before this edit.
        if tg_op = 'UPDATE' and new.status = 'SCHEDULED'
           and new.shift_date = old.shift_date
           and new.start_time >= capacity.start_time and new.end_time <= capacity.end_time
           and exists (
               select 1 from employees
               where id = new.employee_id and company_id = source_employee.company_id
                 and sector_id = source_employee.sector_id
           ) then
            continue;
        end if;

        if (select count(*)
            from work_shifts ws join employees e on e.id = ws.employee_id
            where e.company_id = source_employee.company_id and e.sector_id = source_employee.sector_id
              and ws.status = 'SCHEDULED' and ws.shift_date = old.shift_date
              and ws.start_time >= capacity.start_time and ws.end_time <= capacity.end_time
        ) < capacity.min_employees_required then
            raise exception 'Capacidade minima operacional do setor insuficiente';
        end if;
    end loop;
    return null;
end;
$$;

-- AFTER sees the resulting rows, including replacements in the same statement.
create or replace trigger trg_check_operational_capacity
after update or delete on work_shifts
for each row when (old.status = 'SCHEDULED')
execute function tg_validate_operational_capacity();
