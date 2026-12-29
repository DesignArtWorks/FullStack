package com.escala.authservice.core.scheduling.domain.publication;

import com.escala.authservice.entity.ShiftStatus;
import com.escala.authservice.scheduling.domain.enums.PadraoEscala;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/** Turno que ja existe na escala diaria. {@code cycleId} e nulo quando ele nao veio de um ciclo. */
public record CurrentShift(
        UUID id,
        UUID employeeId,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        ShiftStatus status,
        PadraoEscala pattern,
        UUID cycleId,
        long version
) {
    public boolean active() {
        return status != ShiftStatus.CANCELLED;
    }
}
