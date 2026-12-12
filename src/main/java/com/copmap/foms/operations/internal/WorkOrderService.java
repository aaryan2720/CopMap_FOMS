package com.copmap.foms.operations.internal;

import com.copmap.foms.iam.AuthenticatedUser;
import com.copmap.foms.iam.Role;
import com.copmap.foms.iam.UserLookupPort;
import com.copmap.foms.iam.UserSummary;
import com.copmap.foms.operations.WorkOrderAssignedEvent;
import com.copmap.foms.operations.WorkOrderStatus;
import com.copmap.foms.operations.WorkOrderStatusChangedEvent;
import com.copmap.foms.requests.RequestStatus;
import com.copmap.foms.requests.ServiceRequestPort;
import com.copmap.foms.requests.ServiceRequestSummary;
import com.copmap.foms.shared.exception.ConflictException;
import com.copmap.foms.shared.exception.ResourceNotFoundException;
import com.copmap.foms.shared.redis.RedisDistributedLock;
import com.copmap.foms.shared.redis.RedisIdempotencyService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
class WorkOrderService {

    private static final Duration LOCK_TTL = Duration.ofSeconds(10);
    private static final Duration IDEMPOTENCY_TTL = Duration.ofHours(24);

    private final WorkOrderRepository workOrderRepository;
    private final TechnicianAssignmentRepository assignmentRepository;
    private final ServiceRequestPort serviceRequestPort;
    private final UserLookupPort userLookupPort;
    private final RedisDistributedLock distributedLock;
    private final RedisIdempotencyService idempotencyService;
    private final StringRedisTemplate redisTemplate;
    private final ApplicationEventPublisher eventPublisher;

    WorkOrderService(
            WorkOrderRepository workOrderRepository,
            TechnicianAssignmentRepository assignmentRepository,
            ServiceRequestPort serviceRequestPort,
            UserLookupPort userLookupPort,
            RedisDistributedLock distributedLock,
            RedisIdempotencyService idempotencyService,
            StringRedisTemplate redisTemplate,
            ApplicationEventPublisher eventPublisher
    ) {
        this.workOrderRepository = workOrderRepository;
        this.assignmentRepository = assignmentRepository;
        this.serviceRequestPort = serviceRequestPort;
        this.userLookupPort = userLookupPort;
        this.distributedLock = distributedLock;
        this.idempotencyService = idempotencyService;
        this.redisTemplate = redisTemplate;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    WorkOrderEntity createFromRequest(
            UUID serviceRequestId,
            String checklist,
            Instant scheduledStart,
            UUID actorId
    ) {
        ServiceRequestSummary sr = serviceRequestPort.findById(serviceRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Service request not found: " + serviceRequestId));

        if (sr.status() != RequestStatus.APPROVED) {
            throw new ConflictException("Service request must be APPROVED before creating a work order. Current: " + sr.status());
        }

        String woNumber = "WO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        WorkOrderEntity saved = workOrderRepository.save(
                WorkOrderEntity.createNew(woNumber, sr.id(), sr.zoneId(), checklist, scheduledStart)
        );

        serviceRequestPort.markInExecution(sr.id(), actorId);

        if (sr.slaDueAt() != null) {
            redisTemplate.opsForZSet().add("ops:sla:queue", saved.getId().toString(), sr.slaDueAt().getEpochSecond());
        }

        eventPublisher.publishEvent(new WorkOrderStatusChangedEvent(
                saved.getId(),
                saved.getWorkOrderNumber(),
                null,
                saved.getStatus().name(),
                saved.getZoneId(),
                actorId,
                "Work order created from " + sr.requestNumber(),
                Instant.now()
        ));

        return saved;
    }

    @Transactional(readOnly = true)
    Page<WorkOrderEntity> search(UUID zoneId, WorkOrderStatus status, Pageable pageable) {
        return workOrderRepository.search(zoneId, status, pageable);
    }

    @Transactional(readOnly = true)
    WorkOrderEntity getById(UUID id) {
        return workOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Work order not found: " + id));
    }

    @Transactional
    WorkOrderEntity assignTechnician(UUID workOrderId, UUID technicianId, UUID actorId) {
        String lockKey = "lock:tech:" + technicianId;
        String lockToken = distributedLock.tryAcquire(lockKey, LOCK_TTL)
                .orElseThrow(() -> new ConflictException("Technician is currently being assigned by another planner. Retry shortly."));

        try {
            WorkOrderEntity workOrder = getById(workOrderId);
            UserSummary tech = userLookupPort.findById(technicianId)
                    .orElseThrow(() -> new ResourceNotFoundException("Technician not found: " + technicianId));

            if (!tech.active() || tech.role() != Role.FIELD_TECHNICIAN) {
                throw new ConflictException("User is not an active FIELD_TECHNICIAN: " + technicianId);
            }
            if (assignmentRepository.existsByTechnicianIdAndAssignmentStatus(technicianId, "ACTIVE")) {
                throw new ConflictException("Technician already has an active work order assignment.");
            }

            String previousStatus = workOrder.getStatus().name();
            workOrder.transitionTo(WorkOrderStatus.ASSIGNED, "Assigned to " + tech.fullName());
            WorkOrderEntity saved = workOrderRepository.save(workOrder);

            assignmentRepository.save(TechnicianAssignmentEntity.createActive(workOrderId, technicianId, actorId));
            redisTemplate.opsForHash().put("ops:zone:" + workOrder.getZoneId() + ":techs", technicianId.toString(), "BUSY");

            Instant now = Instant.now();
            eventPublisher.publishEvent(new WorkOrderAssignedEvent(
                    saved.getId(),
                    saved.getWorkOrderNumber(),
                    technicianId,
                    actorId,
                    saved.getZoneId(),
                    now
            ));
            eventPublisher.publishEvent(new WorkOrderStatusChangedEvent(
                    saved.getId(),
                    saved.getWorkOrderNumber(),
                    previousStatus,
                    saved.getStatus().name(),
                    saved.getZoneId(),
                    actorId,
                    "Technician assigned: " + tech.email(),
                    now
            ));

            return saved;
        } finally {
            distributedLock.release(lockKey, lockToken);
        }
    }

    @Transactional
    WorkOrderController.WorkOrderResponse transitionStatus(
            UUID workOrderId,
            WorkOrderStatus targetStatus,
            String notes,
            String idempotencyKey,
            AuthenticatedUser actor
    ) {
        String cacheKey = (idempotencyKey != null && !idempotencyKey.isBlank())
                ? "idem:" + actor.userId() + ":" + workOrderId + ":" + idempotencyKey
                : null;

        if (cacheKey != null) {
            Optional<WorkOrderController.WorkOrderResponse> cached = idempotencyService.getCached(
                    cacheKey, WorkOrderController.WorkOrderResponse.class
            );
            if (cached.isPresent()) {
                return cached.get();
            }
        }

        WorkOrderEntity workOrder = getById(workOrderId);
        enforceActorTransitionPermission(workOrderId, targetStatus, actor);

        String previousStatus = workOrder.getStatus().name();
        workOrder.transitionTo(targetStatus, notes);
        WorkOrderEntity saved = workOrderRepository.save(workOrder);

        if (targetStatus == WorkOrderStatus.VERIFIED_CLOSED) {
            assignmentRepository.findByWorkOrderIdAndAssignmentStatus(workOrderId, "ACTIVE")
                    .ifPresent(assignment -> {
                        assignment.markUnassigned();
                        assignmentRepository.save(assignment);
                        redisTemplate.opsForHash().put(
                                "ops:zone:" + saved.getZoneId() + ":techs",
                                assignment.getTechnicianId().toString(),
                                "AVAILABLE"
                        );
                    });
            redisTemplate.opsForZSet().remove("ops:sla:queue", saved.getId().toString());
        }

        eventPublisher.publishEvent(new WorkOrderStatusChangedEvent(
                saved.getId(),
                saved.getWorkOrderNumber(),
                previousStatus,
                saved.getStatus().name(),
                saved.getZoneId(),
                actor.userId(),
                notes,
                Instant.now()
        ));

        WorkOrderController.WorkOrderResponse response = WorkOrderController.WorkOrderResponse.from(saved);
        if (cacheKey != null) {
            idempotencyService.store(cacheKey, response, IDEMPOTENCY_TTL);
        }
        return response;
    }

    private void enforceActorTransitionPermission(UUID workOrderId, WorkOrderStatus targetStatus, AuthenticatedUser actor) {
        if (actor.role() == Role.FIELD_TECHNICIAN) {
            TechnicianAssignmentEntity active = assignmentRepository.findByWorkOrderIdAndAssignmentStatus(workOrderId, "ACTIVE")
                    .orElseThrow(() -> new AccessDeniedException("No active assignment for this work order."));
            if (!active.getTechnicianId().equals(actor.userId())) {
                throw new AccessDeniedException("Technicians can only update work orders assigned to them.");
            }
            if (targetStatus == WorkOrderStatus.VERIFIED_CLOSED || targetStatus == WorkOrderStatus.REOPENED) {
                throw new AccessDeniedException("Only supervisors or managers can verify or reopen work orders.");
            }
        }
    }
}
