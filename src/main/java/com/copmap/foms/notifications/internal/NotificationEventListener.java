package com.copmap.foms.notifications.internal;

import com.copmap.foms.operations.SlaBreachDetectedEvent;
import com.copmap.foms.operations.WorkOrderAssignedEvent;
import com.copmap.foms.operations.WorkOrderStatusChangedEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;

@Component
class NotificationEventListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationEventListener.class);

    private final AlertEventRepository alertRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    NotificationEventListener(
            AlertEventRepository alertRepository,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper
    ) {
        this.alertRepository = alertRepository;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onWorkOrderAssigned(WorkOrderAssignedEvent event) {
        String msg = "WorkOrder %s assigned to technician %s".formatted(event.workOrderNumber(), event.technicianId());
        alertRepository.save(AlertEventEntity.create(
                event.workOrderId(),
                event.zoneId(),
                "TECHNICIAN_ASSIGNED",
                "INFO",
                msg
        ));

        log.info("[MOCK-WHATSAPP/FCM] Dispatching alert to technician={}: {}", event.technicianId(), msg);
        publishToRedis(event.zoneId().toString(), Map.of(
                "type", "WORK_ORDER_ASSIGNED",
                "workOrderId", event.workOrderId(),
                "workOrderNumber", event.workOrderNumber(),
                "technicianId", event.technicianId(),
                "occurredAt", event.occurredAt().toString()
        ));
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onWorkOrderStatusChanged(WorkOrderStatusChangedEvent event) {
        String severity = "ON_HOLD".equals(event.newStatus()) || "REOPENED".equals(event.newStatus())
                ? "WARNING"
                : "INFO";
        String msg = "WorkOrder %s transitioned from %s to %s".formatted(
                event.workOrderNumber(), event.previousStatus(), event.newStatus()
        );

        alertRepository.save(AlertEventEntity.create(
                event.workOrderId(),
                event.zoneId(),
                "STATUS_CHANGE",
                severity,
                msg
        ));

        log.info("[OPS-ALERT][{}] {}", severity, msg);
        publishToRedis(event.zoneId().toString(), Map.of(
                "type", "WORK_ORDER_STATUS_CHANGED",
                "workOrderId", event.workOrderId(),
                "workOrderNumber", event.workOrderNumber(),
                "previousStatus", String.valueOf(event.previousStatus()),
                "newStatus", event.newStatus(),
                "severity", severity,
                "occurredAt", event.occurredAt().toString()
        ));
    }

    @Async
    @EventListener
    public void onSlaBreachDetected(SlaBreachDetectedEvent event) {
        String msg = "SLA BREACH: WorkOrder %s is overdue while in status %s"
                .formatted(event.workOrderNumber(), event.currentStatus());

        alertRepository.save(AlertEventEntity.create(
                event.workOrderId(),
                event.zoneId(),
                "SLA_BREACH",
                "CRITICAL",
                msg
        ));

        log.warn("[ESCALATION-ALERT][CRITICAL] {}", msg);
        publishToRedis(event.zoneId().toString(), Map.of(
                "type", "SLA_BREACH",
                "workOrderId", event.workOrderId(),
                "workOrderNumber", event.workOrderNumber(),
                "currentStatus", event.currentStatus(),
                "severity", "CRITICAL",
                "occurredAt", event.detectedAt().toString()
        ));
    }

    private void publishToRedis(String zoneId, Map<String, Object> payload) {
        try {
            String channel = "ops:events:" + zoneId;
            redisTemplate.convertAndSend(channel, objectMapper.writeValueAsString(payload));
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize SSE Redis event", e);
        } catch (Exception e) {
            log.warn("Redis Pub/Sub unavailable, skipping live broadcast: {}", e.getMessage());
        }
    }
}
