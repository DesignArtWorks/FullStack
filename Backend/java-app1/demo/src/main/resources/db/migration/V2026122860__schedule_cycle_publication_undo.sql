-- 184-ciclo-escala-diaria T017: desfazer uma publicacao so e permitido quando nada mudou depois dela.

-- Instante, no relogio do banco, em que a publicacao terminou de gravar a escala diaria.
-- Nulo nas publicacoes anteriores a esta versao, que nao podem ser desfeitas.
alter table schedule_cycle_publications add column if not exists applied_at timestamptz;

-- Ultima alteracao de cada linha, mantida pelo banco para valer em qualquer caminho de escrita.
create or replace function tg_set_changed_at()
returns trigger as $$
begin
    new.changed_at := clock_timestamp();
    return new;
end;
$$ language plpgsql;

alter table work_shifts add column if not exists changed_at timestamptz not null default clock_timestamp();
alter table shift_swap_requests add column if not exists changed_at timestamptz not null default clock_timestamp();
alter table absences add column if not exists changed_at timestamptz not null default clock_timestamp();

drop trigger if exists trg_work_shifts_changed_at on work_shifts;
create trigger trg_work_shifts_changed_at
    before insert or update on work_shifts
    for each row execute function tg_set_changed_at();

drop trigger if exists trg_shift_swap_requests_changed_at on shift_swap_requests;
create trigger trg_shift_swap_requests_changed_at
    before insert or update on shift_swap_requests
    for each row execute function tg_set_changed_at();

drop trigger if exists trg_absences_changed_at on absences;
create trigger trg_absences_changed_at
    before insert or update on absences
    for each row execute function tg_set_changed_at();

-- Busca do que cada publicacao criou e cancelou.
create index if not exists idx_work_shifts_publication on work_shifts (cycle_publication_id)
    where cycle_publication_id is not null;
create index if not exists idx_work_shifts_cancelled_by_publication on work_shifts (cancelled_by_publication_id)
    where cancelled_by_publication_id is not null;
create index if not exists idx_shift_swaps_cancelled_by_publication on shift_swap_requests (cancelled_by_publication_id)
    where cancelled_by_publication_id is not null;
