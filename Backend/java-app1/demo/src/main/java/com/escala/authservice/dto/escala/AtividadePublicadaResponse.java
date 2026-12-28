package com.escala.authservice.dto.escala;

import com.escala.authservice.core.scheduling.domain.publication.PublishedActivity;

import java.time.LocalDate;

/** Treinamento ou curso publicado para o proprio colaborador. Nao e um turno e nao aceita troca. */
public record AtividadePublicadaResponse(LocalDate date, String legendCode, String legendLabel, String workMode) {
    public static AtividadePublicadaResponse from(PublishedActivity activity) {
        return new AtividadePublicadaResponse(
                activity.date(), activity.legendCode(), activity.legendLabel(), activity.workMode());
    }
}
