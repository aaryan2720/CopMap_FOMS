package com.copmap.foms.requests.internal;

import com.copmap.foms.requests.RequestPriority;
import com.copmap.foms.requests.RequestStatus;
import com.copmap.foms.shared.exception.InvalidStateTransitionException;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "service_requests")
public class ServiceRequestEntity {

    @Id
    private UUID id;

    @Column(name = "request_number", nullable = false, unique = true)
    private String requestNumber;

    @Column(nullable = false)
    private String title;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestStatus status;

    @Column(name = "zone_id", nullable = false)
    private UUID zoneId;

    @Column(name = "department_id", nullable = false)
    private UUID departmentId;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "triaged_by")
    private UUID triagedBy;

    @Column(name = "sla_due_at")
    private Instant slaDueAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ServiceRequestEntity() {
    }

    static ServiceRequestEntity createNew(
            String requestNumber,
            String title,
            String description,
            RequestPriority priority,
            UUID zoneId,
            UUID departmentId,
            UUID createdBy
    ) {
        Instant now = Instant.now();
        ServiceRequestEntity entity = new ServiceRequestEntity();
        entity.id = UUID.randomUUID();
        entity.requestNumber = requestNumber;
        entity.title = title;
        entity.description = description;
        entity.priority = priority;
        entity.status = RequestStatus.SUBMITTED;
        entity.zoneId = zoneId;
        entity.departmentId = departmentId;
        entity.createdBy = createdBy;
        entity.createdAt = now;
        entity.updatedAt = now;
        return entity;
    }

    void triage(RequestPriority newPriority, RequestStatus targetStatus, Instant slaDueAt, UUID actorId) {
        if (this.status != RequestStatus.SUBMITTED && this.status != RequestStatus.TRIAGED) {
            throw new InvalidStateTransitionException(
                    this.status.name(),
                    targetStatus.name(),
                    List.of(RequestStatus.TRIAGED.name(), RequestStatus.APPROVED.name(), RequestStatus.REJECTED.name())
            );
        }
        if (targetStatus != RequestStatus.TRIAGED
                && targetStatus != RequestStatus.APPROVED
                && targetStatus != RequestStatus.REJECTED) {
            throw new InvalidStateTransitionException(
                    this.status.name(),
                    targetStatus.name(),
                    List.of(RequestStatus.TRIAGED.name(), RequestStatus.APPROVED.name(), RequestStatus.REJECTED.name())
            );
        }
        this.priority = newPriority;
        this.status = targetStatus;
        this.slaDueAt = slaDueAt;
        this.triagedBy = actorId;
        this.updatedAt = Instant.now();
    }

    void markInExecution() {
        if (this.status != RequestStatus.APPROVED) {
            throw new InvalidStateTransitionException(
                    this.status.name(),
                    RequestStatus.IN_EXECUTION.name(),
                    List.of(RequestStatus.IN_EXECUTION.name())
            );
        }
        this.status = RequestStatus.IN_EXECUTION;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getRequestNumber() { return requestNumber; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public RequestPriority getPriority() { return priority; }
    public RequestStatus getStatus() { return status; }
    public UUID getZoneId() { return zoneId; }
    public UUID getDepartmentId() { return departmentId; }
    public UUID getCreatedBy() { return createdBy; }
    public UUID getTriagedBy() { return triagedBy; }
    public Instant getSlaDueAt() { return slaDueAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
