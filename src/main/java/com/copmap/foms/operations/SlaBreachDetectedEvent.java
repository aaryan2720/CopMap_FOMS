package com.copmap.foms.operations;

import java.time.Instant;
import java.util.UUID;

public record SlaBreachDetectedEvent(
        UUID workOrderId,
        String workOrderNumber,
        String currentStatus,
        UUID zoneId,
        Instant detectedAt
) {
}
