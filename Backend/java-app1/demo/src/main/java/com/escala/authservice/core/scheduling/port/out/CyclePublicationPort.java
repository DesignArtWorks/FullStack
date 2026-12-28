package com.escala.authservice.core.scheduling.port.out;

import com.escala.authservice.core.scheduling.domain.publication.CurrentShift;
import com.escala.authservice.core.scheduling.domain.publication.CurrentSwap;
import com.escala.authservice.core.scheduling.domain.publication.PersonDay;
import com.escala.authservice.core.scheduling.domain.publication.PublicationPlan;
import com.escala.authservice.entity.ScheduleCycle;
import com.escala.authservice.entity.ScheduleCycleAssignment;
import com.escala.authservice.entity.ScheduleCyclePublication;
import com.escala.authservice.entity.User;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Leitura e gravacao da publicacao de um ciclo. Toda consulta e limitada a empresa do ciclo. */
public interface CyclePublicationPort {
    Optional<ScheduleCyclePublication> findCurrent(ScheduleCycle cycle);

    Set<UUID> employeesOf(ScheduleCyclePublication publication);

    /** Outros ciclos publicados da empresa no mesmo mes. */
    Set<UUID> otherLiveCycles(ScheduleCycle cycle);

    /**
     * Dias destas pessoas na versao vigente dos ciclos. Uma retificacao em edicao nao conta;
     * ciclos publicados antes de existir a copia usam as proprias atribuicoes.
     */
    Set<PersonDay> publishedDays(UUID companyId, Set<UUID> cycleIds, Collection<UUID> employeeIds, LocalDate from);

    List<CurrentShift> activeShifts(UUID companyId, Collection<UUID> employeeIds, LocalDate from, LocalDate to);

    /** Trocas pendentes ou aplicadas com algum dos dois dias a partir da data. */
    List<CurrentSwap> reversibleSwaps(UUID companyId, Collection<UUID> employeeIds, LocalDate from);

    ScheduleCyclePublication apply(
            ScheduleCycle cycle,
            User publishedBy,
            LocalDate effectiveFrom,
            List<ScheduleCycleAssignment> assignments,
            PublicationPlan plan
    );
}
