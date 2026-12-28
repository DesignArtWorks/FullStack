-- 184-ciclo-escala-diaria T003: publicar o ciclo mensal grava a escala diaria.

-- Horario padrao do ciclo e ajuste por dia (FR-009).
alter table schedule_cycles add column if not exists default_start_time time(0);
alter table schedule_cycles add column if not exists default_end_time time(0);
alter table schedule_cycle_assignments add column if not exists start_time time(0);
alter table schedule_cycle_assignments add column if not exists end_time time(0);

do $$
begin
    if exists (
        select 1 from schedule_cycle_assignments
        group by cycle_id, employee_id, assignment_date
        having count(*) > 1
    ) then
        raise exception 'Existem atribuicoes duplicadas (cycle_id, employee_id, assignment_date) em '
            'schedule_cycle_assignments. Remova as repetidas manualmente antes de aplicar esta migration.';
    end if;
    if not exists (
        select 1 from pg_constraint
        where conname = 'uk_schedule_cycle_assignment_employee_date'
          and conrelid = 'schedule_cycle_assignments'::regclass
    ) then
        alter table schedule_cycle_assignments
            add constraint uk_schedule_cycle_assignment_employee_date
            unique (cycle_id, employee_id, assignment_date);
    end if;
end $$;

-- Copia de cada versao publicada (FR-007).
create table if not exists schedule_cycle_publications (
    id uuid primary key,
    company_id uuid not null references companies(id),
    cycle_id uuid not null references schedule_cycles(id),
    business_version integer not null,
    status varchar(32) not null,
    effective_from date not null,
    published_at timestamptz not null,
    published_by_id uuid not null references users(id),
    created_shifts integer not null,
    cancelled_shifts integer not null,
    cancelled_swaps integer not null,
    kept_swaps integer not null,
    constraint uk_schedule_cycle_publication_version unique (cycle_id, business_version)
);
create unique index if not exists uq_schedule_cycle_publication_current
    on schedule_cycle_publications (cycle_id) where status = 'CURRENT';
create index if not exists idx_schedule_cycle_publications_company
    on schedule_cycle_publications (company_id);

create table if not exists schedule_cycle_publication_items (
    id uuid primary key,
    company_id uuid not null references companies(id),
    publication_id uuid not null references schedule_cycle_publications(id),
    employee_id uuid not null references employees(id),
    assignment_date date not null,
    legend_code varchar(255) not null,
    legend_label varchar(255) not null,
    legend_impact varchar(255) not null,
    planned_minutes bigint not null,
    modality varchar(255) not null,
    start_time time(0),
    end_time time(0),
    constraint uk_schedule_cycle_publication_item unique (publication_id, employee_id, assignment_date)
);
create index if not exists idx_schedule_cycle_publication_items_employee_date
    on schedule_cycle_publication_items (company_id, employee_id, assignment_date);

-- Origem do turno e vinculo com a publicacao que o cancelou (FR-003).
alter table work_shifts add column if not exists schedule_cycle_id uuid references schedule_cycles(id);
alter table work_shifts add column if not exists cycle_publication_id uuid references schedule_cycle_publications(id);
alter table work_shifts add column if not exists cancelled_by_publication_id uuid references schedule_cycle_publications(id);
alter table work_shifts add column if not exists status_before_cancellation varchar(255);
create index if not exists idx_work_shifts_cycle on work_shifts (schedule_cycle_id)
    where schedule_cycle_id is not null;

-- Esta restricao so existe em bancos criados por ddl-auto: ela conta turnos cancelados e
-- impediria a substituicao. uq_work_shifts_active_employee_day continua valendo.
alter table work_shifts drop constraint if exists uk_work_shift_employee_date;

-- Trocas desfeitas pela publicacao (FR-004).
alter table shift_swap_requests add column if not exists compensation_shift_id uuid references work_shifts(id);
alter table shift_swap_requests add column if not exists cancelled_by_publication_id uuid references schedule_cycle_publications(id);
alter table shift_swap_requests add column if not exists status_before_cancellation varchar(255);
alter table shift_swap_requests add column if not exists cancellation_reason varchar(255);

update shift_swap_requests swap
set compensation_shift_id = shift.id
from work_shifts shift
where swap.compensation_shift_id is null
  and shift.employee_id = swap.requester_id
  and shift.shift_date = swap.compensation_date
  and shift.notes = 'Compensacao da troca #' || swap.id;
