package com.copmap.foms.requests.internal;

import com.copmap.foms.iam.AuthenticatedUser;
import com.copmap.foms.requests.RequestPriority;
import com.copmap.foms.requests.RequestStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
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
@RequestMapping("/api/v1/service-requests")
class ServiceRequestController {

    private final ServiceRequestService service;

    ServiceRequestController(ServiceRequestService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('REQUESTER', 'OPERATIONS_MANAGER', 'FIELD_TECHNICIAN', 'REGIONAL_SUPERVISOR', 'SYSTEM_ADMIN')")
    ServiceRequestResponse create(
            @Valid @RequestBody CreateServiceRequest payload,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        ServiceRequestEntity entity = service.create(
                payload.title(),
                payload.description(),
                payload.priority(),
                payload.zoneId(),
                payload.departmentId(),
                user.userId()
        );
        return ServiceRequestResponse.from(entity);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OPERATIONS_MANAGER', 'REGIONAL_SUPERVISOR', 'SYSTEM_ADMIN')")
    Page<ServiceRequestResponse> search(
            @RequestParam(required = false) UUID zoneId,
            @RequestParam(required = false) RequestStatus status,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return service.search(zoneId, status, pageable).map(ServiceRequestResponse::from);
    }

    @GetMapping("/{id}")
    ServiceRequestResponse getById(@PathVariable UUID id) {
        return ServiceRequestResponse.from(service.getById(id));
    }

    @PatchMapping("/{id}/triage")
    @PreAuthorize("hasAnyRole('OPERATIONS_MANAGER', 'REGIONAL_SUPERVISOR', 'SYSTEM_ADMIN')")
    ServiceRequestResponse triage(
            @PathVariable UUID id,
            @Valid @RequestBody TriageRequest payload,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        ServiceRequestEntity entity = service.triage(
                id,
                payload.priority(),
                payload.status(),
                payload.slaHours(),
                user.userId()
        );
        return ServiceRequestResponse.from(entity);
    }

    record CreateServiceRequest(
            @NotBlank String title,
            String description,
            @NotNull RequestPriority priority,
            @NotNull UUID zoneId,
            @NotNull UUID departmentId
    ) {}

    record TriageRequest(
            @NotNull RequestPriority priority,
            @NotNull RequestStatus status,
            Integer slaHours
    ) {}

    record ServiceRequestResponse(
            UUID id,
            String requestNumber,
            String title,
            String description,
            RequestPriority priority,
            RequestStatus status,
            UUID zoneId,
            UUID departmentId,
            UUID createdBy,
            UUID triagedBy,
            Instant slaDueAt,
            Instant createdAt
    ) {
        static ServiceRequestResponse from(ServiceRequestEntity e) {
            return new ServiceRequestResponse(
                    e.getId(),
                    e.getRequestNumber(),
                    e.getTitle(),
                    e.getDescription(),
                    e.getPriority(),
                    e.getStatus(),
                    e.getZoneId(),
                    e.getDepartmentId(),
                    e.getCreatedBy(),
                    e.getTriagedBy(),
                    e.getSlaDueAt(),
                    e.getCreatedAt()
            );
        }
    }
}
