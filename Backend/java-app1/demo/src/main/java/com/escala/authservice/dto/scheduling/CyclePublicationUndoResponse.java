package com.escala.authservice.dto.scheduling;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Resultado de desfazer a publicacao de um ciclo.
 *
 * @param unchangedDays         dias ja passados ou iniciados, que ficaram como a publicacao deixou
 * @param unlistedUnchangedDays dias que nao couberam na lista
 */
public record CyclePublicationUndoResponse(
        ScheduleCycleResponse cycle,
        int undoneVersion,
        int cancelledShifts,
        int restoredShifts,
        int restoredSwaps,
        List<UnchangedDay> unchangedDays,
        int unlistedUnchangedDays
) {
    public record UnchangedDay(UUID employeeId, String employeeName, LocalDate date) {
    }
}
