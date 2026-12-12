package com.copmap.foms.requests.internal;

import com.copmap.foms.iam.UserLookupPort;
import com.copmap.foms.requests.*;
import com.copmap.foms.shared.exception.ResourceNotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Service
class ServiceRequestService implements ServiceRequestPort {

    private final ServiceRequestRepository repository;
    private final UserLookupPort userLookupPort;
    private final ApplicationEventPublisher eventPublisher;

    ServiceRequestService(
            ServiceRequestRepository repository,
            UserLookupPort userLookupPort,
            ApplicationEventPublisher eventPublisher
    ) {
        this.repository = repository;
        this.userLookupPort = userLookupPort;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    ServiceRequestEntity create(
            String title,
            String description,
            RequestPriority priority,
            UUID zoneId,
            UUID departmentId,
            UUID actorId
    ) {
        if (!userLookupPort.zoneExists(zoneId)) {
            throw new ResourceNotFoundException("Service zone not found: " + zoneId);
        }
        if (!userLookupPort.departmentExists(departmentId)) {
            throw new ResourceNotFoundException("Department not found: " + departmentId);
        }

        String requestNumber = "SR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        ServiceRequestEntity saved = repository.save(
                ServiceRequestEntity.createNew(requestNumber, title, description, priority, zoneId, departmentId, actorId)
        );

        eventPublisher.publishEvent(new ServiceRequestStatusChangedEvent(
                saved.getId(),
                saved.getRequestNumber(),
                null,
                saved.getStatus().name(),
                saved.getZoneId(),
                actorId,
                Instant.now()
        ));
        return saved;
    }

    @Transactional(readOnly = true)
    Page<ServiceRequestEntity> search(UUID zoneId, RequestStatus status, Pageable pageable) {
        return repository.search(zoneId, status, pageable);
    }

    @Transactional(readOnly = true)
    ServiceRequestEntity getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service request not found: " + id));
    }

    @Transactional
    ServiceRequestEntity triage(
            UUID id,
            RequestPriority priority,
            RequestStatus targetStatus,
            Integer slaHours,
            UUID actorId
    ) {
        ServiceRequestEntity entity = getById(id);
        String previous = entity.getStatus().name();
        Instant slaDueAt = slaHours != null
                ? Instant.now().plus(slaHours, ChronoUnit.HOURS)
                : defaultSlaForPriority(priority);

        entity.triage(priority, targetStatus, slaDueAt, actorId);
        ServiceRequestEntity saved = repository.save(entity);

        eventPublisher.publishEvent(new ServiceRequestStatusChangedEvent(
                saved.getId(),
                saved.getRequestNumber(),
                previous,
                saved.getStatus().name(),
                saved.getZoneId(),
                actorId,
                Instant.now()
        ));
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ServiceRequestSummary> findById(UUID requestId) {
        return repository.findById(requestId)
                .map(sr -> new ServiceRequestSummary(
                        sr.getId(),
                        sr.getRequestNumber(),
                        sr.getTitle(),
                        sr.getPriority(),
                        sr.getStatus(),
                        sr.getZoneId(),
                        sr.getDepartmentId(),
                        sr.getSlaDueAt()
                ));
    }

    @Override
    @Transactional
    public void markInExecution(UUID requestId, UUID actorId) {
        ServiceRequestEntity entity = getById(requestId);
        String previous = entity.getStatus().name();
        entity.markInExecution();
        repository.save(entity);

        eventPublisher.publishEvent(new ServiceRequestStatusChangedEvent(
                entity.getId(),
                entity.getRequestNumber(),
                previous,
                entity.getStatus().name(),
                entity.getZoneId(),
                actorId,
                Instant.now()
        ));
    }

    private Instant defaultSlaForPriority(RequestPriority priority) {
        long hours = switch (priority) {
            case CRITICAL -> 2;
            case HIGH -> 6;
            case MEDIUM -> 24;
            case LOW -> 72;
        };
        return Instant.now().plus(hours, ChronoUnit.HOURS);
    }
}
