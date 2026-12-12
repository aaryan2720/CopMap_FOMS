package com.copmap.foms.audit.internal;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/audit-trail")
class AuditController {

    private final ActivityLogRepository repository;

    AuditController(ActivityLogRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/{entityType}/{entityId}")
    @PreAuthorize("hasAnyRole('OPERATIONS_MANAGER', 'REGIONAL_SUPERVISOR', 'SYSTEM_ADMIN')")
    List<AuditEntryResponse> getAuditTrail(
            @PathVariable String entityType,
            @PathVariable UUID entityId
    ) {
        return repository.findByEntityTypeAndEntityIdOrderByCreatedAtAsc(entityType.toUpperCase(), entityId)
                .stream()
                .map(AuditEntryResponse::from)
                .toList();
    }

    record AuditEntryResponse(
            UUID id,
            String entityType,
            UUID entityId,
            String previousStatus,
            String newStatus,
            UUID actorId,
            String metadata,
            Instant createdAt
    ) {
        static AuditEntryResponse from(ActivityLogEntity e) {
            return new AuditEntryResponse(
                    e.getId(),
                    e.getEntityType(),
                    e.getEntityId(),
                    e.getPreviousStatus(),
                    e.getNewStatus(),
                    e.getActorId(),
                    e.getMetadata(),
                    e.getCreatedAt()
            );
        }
    }
}
