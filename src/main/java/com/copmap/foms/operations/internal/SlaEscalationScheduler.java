package com.copmap.foms.operations.internal;

import com.copmap.foms.operations.SlaBreachDetectedEvent;
import com.copmap.foms.operations.WorkOrderStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Component
class SlaEscalationScheduler {

    private static final Logger log = LoggerFactory.getLogger(SlaEscalationScheduler.class);
    private static final String SLA_QUEUE_KEY = "ops:sla:queue";

    private final StringRedisTemplate redisTemplate;
    private final WorkOrderRepository workOrderRepository;
    private final ApplicationEventPublisher eventPublisher;

    SlaEscalationScheduler(
            StringRedisTemplate redisTemplate,
            WorkOrderRepository workOrderRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.redisTemplate = redisTemplate;
        this.workOrderRepository = workOrderRepository;
        this.eventPublisher = eventPublisher;
    }

    @Scheduled(fixedDelayString = "${foms.sla.check-interval-ms:60000}")
    void scanOverdueWorkOrders() {
        try {
            long nowEpoch = Instant.now().getEpochSecond();
            Set<String> overdueIds = redisTemplate.opsForZSet().rangeByScore(SLA_QUEUE_KEY, 0, nowEpoch);
            if (overdueIds == null || overdueIds.isEmpty()) {
                return;
            }

            for (String rawId : overdueIds) {
                UUID woId = UUID.fromString(rawId);
                workOrderRepository.findById(woId).ifPresent(wo -> {
                    if (wo.getStatus() != WorkOrderStatus.VERIFIED_CLOSED) {
                        log.warn("SLA breach detected for WorkOrder={} (status={})", wo.getWorkOrderNumber(), wo.getStatus());
                        eventPublisher.publishEvent(new SlaBreachDetectedEvent(
                                wo.getId(),
                                wo.getWorkOrderNumber(),
                                wo.getStatus().name(),
                                wo.getZoneId(),
                                Instant.now()
                        ));
                    }
                });
                redisTemplate.opsForZSet().remove(SLA_QUEUE_KEY, rawId);
            }
        } catch (Exception ex) {
            log.debug("Skipping SLA queue scan (Redis unavailable): {}", ex.getMessage());
        }
    }
}
