package com.copmap.foms.requests;

import java.time.Instant;
import java.util.UUID;

public record ServiceRequestSummary(
        UUID id,
        String requestNumber,
        String title,
        RequestPriority priority,
        RequestStatus status,
        UUID zoneId,
        UUID departmentId,
        Instant slaDueAt
) {
}
