package com.escala.authservice.core.scheduling.domain.publication;

import com.escala.authservice.entity.WorkMode;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/** Dia do ciclo mensal. So dias de trabalho geram turno (FR-008) e precisam de horario (FR-009). */
public record PlannedDay(
        UUID employeeId,
        LocalDate date,
        boolean generatesShift,
        LocalTime startTime,
        LocalTime endTime,
        WorkMode workMode
) {
    public boolean missingTime() {
        return generatesShift && (startTime == null || endTime == null);
    }
}
