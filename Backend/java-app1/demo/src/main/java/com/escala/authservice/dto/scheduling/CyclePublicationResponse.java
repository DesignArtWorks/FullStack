package com.escala.authservice.dto.scheduling;

import com.escala.authservice.entity.ScheduleCyclePublication;

import java.time.LocalDate;

/** Efeito da versao publicada na escala diaria. */
public record CyclePublicationResponse(
        int businessVersion,
        LocalDate effectiveFrom,
        int createdShifts,
        int cancelledShifts,
        int cancelledSwaps,
        int keptSwaps
) {
    public static CyclePublicationResponse from(ScheduleCyclePublication publication) {
        return new CyclePublicationResponse(
                publication.getBusinessVersion(),
                publication.getEffectiveFrom(),
                publication.getCreatedShifts(),
                publication.getCancelledShifts(),
                publication.getCancelledSwaps(),
                publication.getKeptSwaps()
        );
    }
}
