package com.copmap.foms.operations.internal;

import com.copmap.foms.iam.UserLookupPort;
import com.copmap.foms.iam.UserSummary;
import com.copmap.foms.operations.WorkOrderPort;
import com.copmap.foms.operations.WorkOrderReportData;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
class WorkOrderPortImpl implements WorkOrderPort {

    private final WorkOrderRepository workOrderRepository;
    private final TechnicianAssignmentRepository assignmentRepository;
    private final UserLookupPort userLookupPort;

    WorkOrderPortImpl(
            WorkOrderRepository workOrderRepository,
            TechnicianAssignmentRepository assignmentRepository,
            UserLookupPort userLookupPort
    ) {
        this.workOrderRepository = workOrderRepository;
        this.assignmentRepository = assignmentRepository;
        this.userLookupPort = userLookupPort;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<WorkOrderReportData> getReportData(UUID workOrderId) {
        return workOrderRepository.findById(workOrderId).map(wo -> {
            String techName = assignmentRepository.findByWorkOrderIdAndAssignmentStatus(workOrderId, "ACTIVE")
                    .flatMap(a -> userLookupPort.findById(a.getTechnicianId()))
                    .map(UserSummary::fullName)
                    .orElse("Unassigned / Completed");

            return new WorkOrderReportData(
                    wo.getId(),
                    wo.getWorkOrderNumber(),
                    wo.getServiceRequestId(),
                    wo.getZoneId(),
                    wo.getStatus(),
                    wo.getChecklist(),
                    wo.getCompletionNotes(),
                    techName,
                    wo.getScheduledStart(),
                    wo.getCompletedAt(),
                    wo.getCreatedAt()
            );
        });
    }
}
