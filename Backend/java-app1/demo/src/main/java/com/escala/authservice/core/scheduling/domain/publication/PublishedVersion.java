package com.escala.authservice.core.scheduling.domain.publication;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Versao publicada de um ciclo, vista por uma pessoa.
 *
 * @param effectiveFrom  primeiro dia em que a versao vale
 * @param reachesPerson  se a pessoa tem algum dia nesta versao
 * @param activities     treinamentos e cursos da pessoa por dia
 */
public record PublishedVersion(
        UUID cycleId,
        boolean archived,
        int businessVersion,
        LocalDate effectiveFrom,
        OffsetDateTime publishedAt,
        boolean reachesPerson,
        Map<LocalDate, PublishedActivity> activities
) {
}
