-- #181: turnos, trocas, ausencias e ciencias passam a gravar a propria empresa.
-- A empresa e a do funcionario na criacao do turno e nao muda depois. As referencias
-- compostas impedem que um registro aponte para outro de empresa diferente.

alter table work_shifts add column if not exists company_id uuid references companies(id);
alter table shift_swap_requests add column if not exists company_id uuid references companies(id);
alter table absences add column if not exists company_id uuid references companies(id);
alter table schedule_validation_acknowledgements add column if not exists company_id uuid references companies(id);

-- O preenchimento nao altera escala, portanto nao deve acionar gatilhos de regra operacional.
alter table work_shifts disable trigger user;

update work_shifts target set company_id = e.company_id
from employees e where e.id = target.employee_id and target.company_id is null;

alter table work_shifts enable trigger user;

update shift_swap_requests target set company_id = ws.company_id
from work_shifts ws where ws.id = target.original_shift_id and target.company_id is null;

update absences target set company_id = e.company_id
from employees e where e.id = target.employee_id and target.company_id is null;

update schedule_validation_acknowledgements target set company_id = c.company_id
from schedule_cycles c where c.id = target.cycle_id and target.company_id is null;

-- Para diante de ambiguidade e informa apenas totais, sem identificadores.
do $$
declare
    without_company bigint;
    inconsistent bigint;
begin
    select (select count(*) from work_shifts where company_id is null)
         + (select count(*) from shift_swap_requests where company_id is null)
         + (select count(*) from absences where company_id is null)
         + (select count(*) from schedule_validation_acknowledgements where company_id is null)
    into without_company;

    select (select count(*) from work_shifts ws join employees e on e.id = ws.employee_id
            where e.company_id is distinct from ws.company_id)
         + (select count(*) from shift_swap_requests s join employees e on e.id = s.requester_id
            where e.company_id is distinct from s.company_id)
    into inconsistent;

    if without_company > 0 or inconsistent > 0 then
        raise exception 'Empresa ambigua: % registros sem empresa e % vinculos entre empresas. '
            'Corrija os registros antes de aplicar esta migration.', without_company, inconsistent;
    end if;
end $$;

alter table work_shifts alter column company_id set not null;
alter table shift_swap_requests alter column company_id set not null;
alter table absences alter column company_id set not null;
alter table schedule_validation_acknowledgements alter column company_id set not null;

alter table employees add constraint uq_employees_id_company unique (id, company_id);
alter table work_shifts add constraint uq_work_shifts_id_company unique (id, company_id);
alter table schedule_cycles add constraint uq_schedule_cycles_id_company unique (id, company_id);

alter table work_shifts add constraint fk_work_shifts_employee_company
    foreign key (employee_id, company_id) references employees (id, company_id);
alter table shift_swap_requests add constraint fk_shift_swap_requester_company
    foreign key (requester_id, company_id) references employees (id, company_id);
alter table shift_swap_requests add constraint fk_shift_swap_shift_company
    foreign key (original_shift_id, company_id) references work_shifts (id, company_id);
alter table absences add constraint fk_absences_employee_company
    foreign key (employee_id, company_id) references employees (id, company_id);
alter table schedule_validation_acknowledgements add constraint fk_schedule_validation_ack_cycle_company
    foreign key (cycle_id, company_id) references schedule_cycles (id, company_id);

-- Vinculos criados pela publicacao do ciclo (V2026122851).
alter table schedule_cycle_publications add constraint uq_schedule_cycle_publications_id_company unique (id, company_id);
alter table schedule_cycle_publications add constraint fk_schedule_cycle_publication_cycle_company
    foreign key (cycle_id, company_id) references schedule_cycles (id, company_id);
alter table schedule_cycle_publication_items add constraint fk_schedule_cycle_publication_item_publication_company
    foreign key (publication_id, company_id) references schedule_cycle_publications (id, company_id);
alter table schedule_cycle_publication_items add constraint fk_schedule_cycle_publication_item_employee_company
    foreign key (employee_id, company_id) references employees (id, company_id);
alter table work_shifts add constraint fk_work_shifts_cycle_company
    foreign key (schedule_cycle_id, company_id) references schedule_cycles (id, company_id);
alter table work_shifts add constraint fk_work_shifts_publication_company
    foreign key (cycle_publication_id, company_id) references schedule_cycle_publications (id, company_id);
alter table work_shifts add constraint fk_work_shifts_cancelled_by_publication_company
    foreign key (cancelled_by_publication_id, company_id) references schedule_cycle_publications (id, company_id);
alter table shift_swap_requests add constraint fk_shift_swap_compensation_company
    foreign key (compensation_shift_id, company_id) references work_shifts (id, company_id);
alter table shift_swap_requests add constraint fk_shift_swap_cancelled_by_publication_company
    foreign key (cancelled_by_publication_id, company_id) references schedule_cycle_publications (id, company_id);

create index if not exists idx_work_shifts_company_date on work_shifts (company_id, shift_date);
create index if not exists idx_shift_swap_company_created on shift_swap_requests (company_id, created_at desc);
create index if not exists idx_absences_company_date on absences (company_id, absence_date);
create index if not exists idx_schedule_validation_ack_company on schedule_validation_acknowledgements (company_id);
