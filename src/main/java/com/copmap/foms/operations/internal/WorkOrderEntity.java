package com.copmap.foms.operations.internal;

import com.copmap.foms.operations.WorkOrderStatus;
import com.copmap.foms.shared.exception.InvalidStateTransitionException;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "work_orders")
public class WorkOrderEntity {

    @Id
    private UUID id;

    @Column(name = "work_order_number", nullable = false, unique = true)
    private String workOrderNumber;

    @Column(name = "service_request_id", nullable = false)
    private UUID serviceRequestId;

    @Column(name = "zone_id", nullable = false)
    private UUID zoneId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WorkOrderStatus status;

    private String checklist;

    @Column(name = "completion_notes")
    private String completionNotes;

    @Column(name = "scheduled_start")
    private Instant scheduledStart;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Version
    private Long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected WorkOrderEntity() {
    }

    static WorkOrderEntity createNew(
            String workOrderNumber,
            UUID serviceRequestId,
            UUID zoneId,
            String checklist,
            Instant scheduledStart
    ) {
        Instant now = Instant.now();
        WorkOrderEntity entity = new WorkOrderEntity();
        entity.id = UUID.randomUUID();
        entity.workOrderNumber = workOrderNumber;
        entity.serviceRequestId = serviceRequestId;
        entity.zoneId = zoneId;
        entity.status = WorkOrderStatus.CREATED;
        entity.checklist = checklist;
        entity.scheduledStart = scheduledStart;
        entity.createdAt = now;
        entity.updatedAt = now;
        return entity;
    }

    void transitionTo(WorkOrderStatus targetStatus, String notes) {
        if (!this.status.canTransitionTo(targetStatus)) {
            throw new InvalidStateTransitionException(
                    this.status.name(),
                    targetStatus.name(),
                    this.status.allowedTransitions().stream().map(Enum::name).toList()
            );
        }
        this.status = targetStatus;
        if (notes != null && !notes.isBlank()) {
            this.completionNotes = notes;
        }
        if (targetStatus == WorkOrderStatus.PENDING_VERIFICATION || targetStatus == WorkOrderStatus.VERIFIED_CLOSED) {
            this.completedAt = Instant.now();
        }
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getWorkOrderNumber() { return workOrderNumber; }
    public UUID getServiceRequestId() { return serviceRequestId; }
    public UUID getZoneId() { return zoneId; }
    public WorkOrderStatus getStatus() { return status; }
    public String getChecklist() { return checklist; }
    public String getCompletionNotes() { return completionNotes; }
    public Instant getScheduledStart() { return scheduledStart; }
    public Instant getCompletedAt() { return completedAt; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
