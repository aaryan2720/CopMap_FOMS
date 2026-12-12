package com.copmap.foms.notifications.internal;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "alerts_events")
public class AlertEventEntity {

    @Id
    private UUID id;

    @Column(name = "work_order_id")
    private UUID workOrderId;

    @Column(name = "zone_id")
    private UUID zoneId;

    @Column(name = "alert_type", nullable = false)
    private String alertType;

    @Column(nullable = false)
    private String severity;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private String message;

    @Column(name = "triggered_at", nullable = false)
    private Instant triggeredAt;

    protected AlertEventEntity() {
    }

    static AlertEventEntity create(
            UUID workOrderId,
            UUID zoneId,
            String alertType,
            String severity,
            String message
    ) {
        AlertEventEntity alert = new AlertEventEntity();
        alert.id = UUID.randomUUID();
        alert.workOrderId = workOrderId;
        alert.zoneId = zoneId;
        alert.alertType = alertType;
        alert.severity = severity;
        alert.status = "SENT";
        alert.message = message;
        alert.triggeredAt = Instant.now();
        return alert;
    }

    public UUID getId() { return id; }
    public UUID getWorkOrderId() { return workOrderId; }
    public UUID getZoneId() { return zoneId; }
    public String getAlertType() { return alertType; }
    public String getSeverity() { return severity; }
    public String getStatus() { return status; }
    public String getMessage() { return message; }
    public Instant getTriggeredAt() { return triggeredAt; }
}
