package com.copmap.foms.requests;

import java.util.Optional;
import java.util.UUID;

/**
 * Public API exposed by the Service Requests module.
 */
public interface ServiceRequestPort {
    Optional<ServiceRequestSummary> findById(UUID requestId);

    void markInExecution(UUID requestId, UUID actorId);
}
