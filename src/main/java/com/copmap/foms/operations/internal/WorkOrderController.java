package com.copmap.foms.operations.internal;

import com.copmap.foms.iam.AuthenticatedUser;
import com.copmap.foms.operations.WorkOrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/work-orders")
class WorkOrderController {

    private final WorkOrderService service;

    WorkOrderController(WorkOrderService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OPERATIONS_MANAGER', 'REGIONAL_SUPERVISOR', 'SYSTEM_ADMIN')")
    WorkOrderResponse create(
            @Valid @RequestBody CreateWorkOrderRequest payload,
            @AuthenticationPrincipal AuthenticatedUser actor
    ) {
        WorkOrderEntity saved = service.createFromRequest(
                payload.serviceRequestId(),
                payload.checklist(),
                payload.scheduledStart(),
                actor.userId()
        );
        return WorkOrderResponse.from(saved);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OPERATIONS_MANAGER', 'REGIONAL_SUPERVISOR', 'FIELD_TECHNICIAN', 'SYSTEM_ADMIN')")
    Page<WorkOrderResponse> search(
            @RequestParam(required = false) UUID zoneId,
            @RequestParam(required = false) WorkOrderStatus status,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return service.search(zoneId, status, pageable).map(WorkOrderResponse::from);
    }

    @GetMapping("/{id}")
    WorkOrderResponse getById(@PathVariable UUID id) {
        return WorkOrderResponse.from(service.getById(id));
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('OPERATIONS_MANAGER', 'REGIONAL_SUPERVISOR', 'SYSTEM_ADMIN')")
    WorkOrderResponse assignTechnician(
            @PathVariable UUID id,
            @Valid @RequestBody AssignTechnicianRequest payload,
            @AuthenticationPrincipal AuthenticatedUser actor
    ) {
        return WorkOrderResponse.from(service.assignTechnician(id, payload.technicianId(), actor.userId()));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('FIELD_TECHNICIAN', 'OPERATIONS_MANAGER', 'REGIONAL_SUPERVISOR', 'SYSTEM_ADMIN')")
    WorkOrderResponse transitionStatus(
            @PathVariable UUID id,
            @Valid @RequestBody StatusTransitionRequest payload,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal AuthenticatedUser actor
    ) {
        return service.transitionStatus(id, payload.status(), payload.notes(), idempotencyKey, actor);
    }

    record CreateWorkOrderRequest(
            @NotNull UUID serviceRequestId,
            String checklist,
            Instant scheduledStart
    ) {}

    record AssignTechnicianRequest(@NotNull UUID technicianId) {}

    record StatusTransitionRequest(
            @NotNull WorkOrderStatus status,
            String notes
    ) {}

    record WorkOrderResponse(
            UUID id,
            String workOrderNumber,
            UUID serviceRequestId,
            UUID zoneId,
            WorkOrderStatus status,
            String checklist,
            String completionNotes,
            Instant scheduledStart,
            Instant completedAt,
            Long version,
            Instant createdAt
    ) {
        static WorkOrderResponse from(WorkOrderEntity e) {
            return new WorkOrderResponse(
                    e.getId(),
                    e.getWorkOrderNumber(),
                    e.getServiceRequestId(),
                    e.getZoneId(),
                    e.getStatus(),
                    e.getChecklist(),
                    e.getCompletionNotes(),
                    e.getScheduledStart(),
                    e.getCompletedAt(),
                    e.getVersion(),
                    e.getCreatedAt()
            );
        }
    }
}
