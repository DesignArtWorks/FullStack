package com.escala.authservice.core.scheduling.port.out;

import com.escala.authservice.core.scheduling.domain.publication.CurrentShift;
import com.escala.authservice.core.scheduling.domain.publication.CurrentSwap;
import com.escala.authservice.core.scheduling.domain.publication.LaterChange;
import com.escala.authservice.core.scheduling.domain.publication.PersonDay;
import com.escala.authservice.core.scheduling.domain.publication.PublicationPlan;
import com.escala.authservice.core.scheduling.domain.publication.UndoPlan;
import com.escala.authservice.entity.ScheduleCycle;
import com.escala.authservice.entity.ScheduleCycleAssignment;
import com.escala.authservice.entity.ScheduleCyclePublication;
import com.escala.authservice.entity.User;

import java.time.LocalDate;
import java.time.OffsetDateTime;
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

    /** Turnos da lista que diferem do que a publicacao de origem gravou, ou que nao vieram de um ciclo. */
    Set<UUID> editedShifts(UUID companyId, Collection<UUID> shiftIds);

    /** Dias em que um turno da versao vigente foi cancelado a mao, fora de uma troca. */
    Set<PersonDay> manuallyRemovedDays(ScheduleCyclePublication publication, LocalDate from);

    /** Versao que valia antes da vigente. */
    Optional<ScheduleCyclePublication> findPrevious(ScheduleCycle cycle);

    /** Todos os dias da copia publicada. */
    Set<PersonDay> daysOf(ScheduleCyclePublication publication);

    /** Dias da copia publicada que geram turno. */
    Set<PersonDay> workDaysOf(ScheduleCyclePublication publication);

    List<CurrentShift> shiftsCreatedBy(ScheduleCyclePublication publication);

    List<CurrentShift> shiftsCancelledBy(ScheduleCyclePublication publication);

    /** Trocas desfeitas pela publicacao, com o status que tinham antes dela. */
    List<CurrentSwap> swapsCancelledBy(ScheduleCyclePublication publication);

    /** O que mudou depois da publicacao para estas pessoas, da data em diante. */
    List<LaterChange> changesSince(
            ScheduleCyclePublication publication, Collection<UUID> employeeIds, LocalDate from, OffsetDateTime dayStart);

    /** Desfaz a publicacao vigente e devolve a vigencia a versao anterior, se houver. */
    void undo(ScheduleCyclePublication publication, ScheduleCyclePublication previous, UndoPlan plan);

    /** Proximo numero livre, maior que o de todas as copias guardadas, inclusive as desfeitas. */
    int nextVersion(ScheduleCycle cycle);
}
