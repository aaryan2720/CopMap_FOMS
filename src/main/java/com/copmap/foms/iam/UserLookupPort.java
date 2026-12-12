package com.copmap.foms.iam;

import java.util.Optional;
import java.util.UUID;

/**
 * Public API exposed by the IAM module for cross-module user, zone, and department validation.
 */
public interface UserLookupPort {
    Optional<UserSummary> findById(UUID userId);

    boolean zoneExists(UUID zoneId);

    boolean departmentExists(UUID departmentId);
}
