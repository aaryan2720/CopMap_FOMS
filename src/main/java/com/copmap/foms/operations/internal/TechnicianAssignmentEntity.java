package com.copmap.foms.operations.internal;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "technician_assignments")
public class TechnicianAssignmentEntity {

    @Id
    private UUID id;

    @Column(name = "work_order_id", nullable = false)
    private UUID workOrderId;

    @Column(name = "technician_id", nullable = false)
    private UUID technicianId;

    @Column(name = "assigned_by", nullable = false)
    private UUID assignedBy;

    @Column(name = "assignment_status", nullable = false)
    private String assignmentStatus;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt;

    @Column(name = "unassigned_at")
    private Instant unassignedAt;

    protected TechnicianAssignmentEntity() {
    }

    static TechnicianAssignmentEntity createActive(UUID workOrderId, UUID technicianId, UUID assignedBy) {
        TechnicianAssignmentEntity entity = new TechnicianAssignmentEntity();
        entity.id = UUID.randomUUID();
        entity.workOrderId = workOrderId;
        entity.technicianId = technicianId;
        entity.assignedBy = assignedBy;
        entity.assignmentStatus = "ACTIVE";
        entity.assignedAt = Instant.now();
        return entity;
    }

    void markUnassigned() {
        this.assignmentStatus = "REASSIGNED";
        this.unassignedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getWorkOrderId() { return workOrderId; }
    public UUID getTechnicianId() { return technicianId; }
    public UUID getAssignedBy() { return assignedBy; }
    public String getAssignmentStatus() { return assignmentStatus; }
    public Instant getAssignedAt() { return assignedAt; }
}
