-- Structural data only. Never grant a role or create a tenant during migration.
insert into roles (id, name)
select gen_random_uuid(), role_name
from (values ('ADMIN'), ('MANAGER'), ('USER'), ('OWNER'), ('LEAD'), ('MARKETING'),
             ('MANAGER_DIRETOR'), ('MANAGER_GERENTE'), ('MANAGER_COORDENADOR'),
             ('MANAGER_SUPERVISOR')) as catalog(role_name)
on conflict (name) do nothing;

-- Keep the deferred constraint trigger from V2026122850. Each queued event
-- must check the final rows, since NEW may already have been replaced.
create or replace function tg_validate_operational_capacity()
returns trigger language plpgsql as $$
declare
    source_employee record;
    capacity record;
    remaining bigint;
    retained boolean;
begin
    if old.status is distinct from 'SCHEDULED' then
        return null;
    end if;

    select company_id, sector_id into source_employee
    from employees where id = old.employee_id;

    for capacity in
        select start_time, end_time, min_employees_required
        from operational_capacities
        where active and company_id = source_employee.company_id
          and target_type = 'SECTOR' and target_id = source_employee.sector_id
          and day_of_week = extract(isodow from old.shift_date)
          and start_time <= old.start_time and end_time >= old.end_time
    loop
        -- A retained shift or a replacement for the same employee does not
        -- worsen an existing deficit. Both must still fit this source window.
        select count(*), bool_or(ws.id = old.id or ws.employee_id = old.employee_id)
        into remaining, retained
        from work_shifts ws join employees e on e.id = ws.employee_id
        where e.company_id = source_employee.company_id and e.sector_id = source_employee.sector_id
          and ws.status in ('SCHEDULED', 'WORKED') and ws.shift_date = old.shift_date
          and ws.start_time >= capacity.start_time and ws.end_time <= capacity.end_time;

        if retained is not true and remaining < capacity.min_employees_required then
            raise exception 'Capacidade minima operacional do setor insuficiente'
                using errcode = 'check_violation';
        end if;
    end loop;
    return null;
end;
$$;
