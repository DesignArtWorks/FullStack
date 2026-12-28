package com.escala.authservice.core.scheduling.domain.publication;

import java.time.LocalDate;

/** Dia publicado sem turno que a pessoa precisa ver, como treinamento ou curso (FR-008). */
public record PublishedActivity(LocalDate date, String legendCode, String legendLabel, String workMode) {
}
