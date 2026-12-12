package com.copmap.foms.operations;

import java.util.Optional;
import java.util.UUID;

/**
 * Public API exposed by the Operations module for downstream consumers (e.g., PDF report generation).
 */
public interface WorkOrderPort {
    Optional<WorkOrderReportData> getReportData(UUID workOrderId);
}
