package com.copmap.foms.operations;

import java.time.Instant;
import java.util.UUID;

public record WorkOrderStatusChangedEvent(
        UUID workOrderId,
        String workOrderNumber,
        String previousStatus,
        String newStatus,
        UUID zoneId,
        UUID actorId,
        String notes,
        Instant occurredAt
) {
}
