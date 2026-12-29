package com.escala.authservice.dto.scheduling;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * O que a publicacao faria agora, sem gravar nada (FR-005).
 *
 * @param reference            enviada na publicacao para detectar mudancas depois da previa
 * @param updatesDailySchedule falso quando a gravacao da escala diaria esta desligada por configuracao
 * @param lostEdits            ajustes feitos a mao que serao perdidos
 * @param losses               primeiras perdas, por data
 * @param unlistedLosses       perdas que nao couberam em {@code losses}
 */
public record CyclePublicationPreviewResponse(
        String reference,
        boolean updatesDailySchedule,
        int businessVersion,
        LocalDate effectiveFrom,
        int createdShifts,
        int cancelledShifts,
        int lostEdits,
        int cancelledSwaps,
        int keptSwaps,
        List<Loss> losses,
        int unlistedLosses
) {
    public enum LossType {
        /** Turno criado ou alterado a mao que sera substituido. */
        EDIT,
        /** Turno retirado a mao que volta a existir. */
        REMOVAL,
        /** Troca que sera desfeita. */
        SWAP
    }

    public record Loss(LossType type, UUID employeeId, String employeeName, LocalDate date) {
    }
}
