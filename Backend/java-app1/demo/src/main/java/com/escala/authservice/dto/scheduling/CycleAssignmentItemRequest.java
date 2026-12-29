package com.escala.authservice.dto.scheduling;

import com.escala.authservice.scheduling.domain.enums.ModalidadeTrabalho;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record CycleAssignmentItemRequest(
        UUID employeeId,
        LocalDate date,
        String legendCode,
        ModalidadeTrabalho modality,
        LocalTime startTime,
        LocalTime endTime
) {
    public CycleAssignmentItemRequest(UUID employeeId, LocalDate date, String legendCode, ModalidadeTrabalho modality) {
        this(employeeId, date, legendCode, modality, null, null);
    }
}
