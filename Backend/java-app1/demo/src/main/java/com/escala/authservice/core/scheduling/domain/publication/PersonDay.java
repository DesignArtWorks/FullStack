package com.escala.authservice.core.scheduling.domain.publication;

import java.time.LocalDate;
import java.util.UUID;

public record PersonDay(UUID employeeId, LocalDate date) {
}
