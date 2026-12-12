package com.copmap.foms.operations;

import java.time.Instant;
import java.util.UUID;

public record WorkOrderAssignedEvent(
        UUID workOrderId,
        String workOrderNumber,
        UUID technicianId,
        UUID assignedBy,
        UUID zoneId,
        Instant occurredAt
) {
}
