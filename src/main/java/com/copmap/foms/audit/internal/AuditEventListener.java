package com.copmap.foms.audit.internal;

import com.copmap.foms.operations.WorkOrderStatusChangedEvent;
import com.copmap.foms.requests.ServiceRequestStatusChangedEvent;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class AuditEventListener {

    private final ActivityLogRepository repository;

    AuditEventListener(ActivityLogRepository repository) {
        this.repository = repository;
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onServiceRequestStatusChanged(ServiceRequestStatusChangedEvent event) {
        repository.save(ActivityLogEntity.create(
                "SERVICE_REQUEST",
                event.requestId(),
                event.previousStatus(),
                event.newStatus(),
                event.actorId(),
                "{\"requestNumber\":\"" + event.requestNumber() + "\"}",
                event.occurredAt()
        ));
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onWorkOrderStatusChanged(WorkOrderStatusChangedEvent event) {
        String safeNotes = event.notes() != null ? event.notes().replace("\"", "'") : "";
        repository.save(ActivityLogEntity.create(
                "WORK_ORDER",
                event.workOrderId(),
                event.previousStatus(),
                event.newStatus(),
                event.actorId(),
                "{\"workOrderNumber\":\"" + event.workOrderNumber() + "\",\"notes\":\"" + safeNotes + "\"}",
                event.occurredAt()
        ));
    }
}
