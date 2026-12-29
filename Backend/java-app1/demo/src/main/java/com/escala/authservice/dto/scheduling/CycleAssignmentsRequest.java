package com.escala.authservice.dto.scheduling;

import java.time.LocalTime;
import java.util.List;

public record CycleAssignmentsRequest(
        List<CycleAssignmentItemRequest> assignments,
        LocalTime defaultStartTime,
        LocalTime defaultEndTime
) {
    public CycleAssignmentsRequest(List<CycleAssignmentItemRequest> assignments) {
        this(assignments, null, null);
    }
}
