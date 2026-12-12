package com.copmap.foms.audit.internal;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "status_updates_activity_logs")
public class ActivityLogEntity {

    @Id
    private UUID id;

    @Column(name = "entity_type", nullable = false)
    private String entityType;

    @Column(name = "entity_id", nullable = false)
    private UUID entityId;

    @Column(name = "previous_status")
    private String previousStatus;

    @Column(name = "new_status", nullable = false)
    private String newStatus;

    @Column(name = "actor_id", nullable = false)
    private UUID actorId;

    private String metadata;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ActivityLogEntity() {
    }

    static ActivityLogEntity create(
            String entityType,
            UUID entityId,
            String previousStatus,
            String newStatus,
            UUID actorId,
            String metadata,
            Instant createdAt
    ) {
        ActivityLogEntity log = new ActivityLogEntity();
        log.id = UUID.randomUUID();
        log.entityType = entityType;
        log.entityId = entityId;
        log.previousStatus = previousStatus;
        log.newStatus = newStatus;
        log.actorId = actorId;
        log.metadata = metadata;
        log.createdAt = createdAt != null ? createdAt : Instant.now();
        return log;
    }

    public UUID getId() { return id; }
    public String getEntityType() { return entityType; }
    public UUID getEntityId() { return entityId; }
    public String getPreviousStatus() { return previousStatus; }
    public String getNewStatus() { return newStatus; }
    public UUID getActorId() { return actorId; }
    public String getMetadata() { return metadata; }
    public Instant getCreatedAt() { return createdAt; }
}
