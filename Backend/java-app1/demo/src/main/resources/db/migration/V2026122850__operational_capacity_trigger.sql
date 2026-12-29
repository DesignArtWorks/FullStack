-- #199 / 184-ciclo-escala-diaria T002: capacidade minima por setor.
-- A versao anterior, criada pela aplicacao, lia o setor (uuid) como bigint e falhava em qualquer
-- alteracao de turno de funcionario com setor. A verificacao passa a ser adiada para o commit:
-- vale o resultado final da transacao, e nao cada linha alterada no caminho.
create or replace function tg_validate_operational_capacity()
returns trigger as $$
declare
    v_sector_id uuid;
    v_min_required integer;
    v_current_active integer;
begin
    if old.status is distinct from 'SCHEDULED' then
        return null;
    end if;

    -- A pessoa continua com turno ativo naquele dia (edicao ou substituicao): nao ha reducao.
    if exists (
        select 1 from work_shifts ws
        where ws.employee_id = old.employee_id
          and ws.shift_date = old.shift_date
          and ws.status in ('SCHEDULED', 'WORKED')
    ) then
        return null;
    end if;

    select e.sector_id into v_sector_id from employees e where e.id = old.employee_id;
    if v_sector_id is null then
        return null;
    end if;

    select max(oc.min_employees_required) into v_min_required
    from operational_capacities oc
    where oc.target_id = v_sector_id
      and oc.target_type = 'SECTOR'
      and oc.active
      and oc.day_of_week = extract(isodow from old.shift_date)
      and oc.start_time <= old.start_time
      and oc.end_time >= old.end_time;
    if v_min_required is null then
        return null;
    end if;

    select count(*) into v_current_active
    from work_shifts ws
    join employees e on e.id = ws.employee_id
    where e.sector_id = v_sector_id
      and ws.shift_date = old.shift_date
      and ws.status in ('SCHEDULED', 'WORKED');

    if v_current_active < v_min_required then
        raise exception 'Capacidade minima operacional do setor nao atendida em %: exige %, ficaram %.',
            old.shift_date, v_min_required, v_current_active
            using errcode = 'check_violation';
    end if;
    return null;
end;
$$ language plpgsql;

drop trigger if exists trg_check_operational_capacity on work_shifts;
create constraint trigger trg_check_operational_capacity
    after update or delete on work_shifts
    deferrable initially deferred
    for each row execute function tg_validate_operational_capacity();
