package com.copmap.foms.requests;

import java.time.Instant;
import java.util.UUID;

public record ServiceRequestStatusChangedEvent(
        UUID requestId,
        String requestNumber,
        String previousStatus,
        String newStatus,
        UUID zoneId,
        UUID actorId,
        Instant occurredAt
) {
}
