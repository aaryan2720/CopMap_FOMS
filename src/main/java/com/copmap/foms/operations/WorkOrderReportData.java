package com.copmap.foms.operations;

import java.time.Instant;
import java.util.UUID;

public record WorkOrderReportData(
        UUID workOrderId,
        String workOrderNumber,
        UUID serviceRequestId,
        UUID zoneId,
        WorkOrderStatus status,
        String checklist,
        String completionNotes,
        String assignedTechnicianName,
        Instant scheduledStart,
        Instant completedAt,
        Instant createdAt
) {
}
