package com.escala.authservice.dto.scheduling;

import java.time.LocalDate;
import java.time.LocalTime;

public record CycleAssignmentResponse(
        String id,
        String employeeId,
        String employeeName,
        LocalDate date,
        String legendCode,
        String legendLabel,
        String legendImpact,
        long plannedMinutes,
        String modality,
        LocalTime startTime,
        LocalTime endTime
) {
}
