package com.copmap.foms.iam;

import java.util.UUID;

public record UserSummary(
        UUID id,
        String email,
        String fullName,
        Role role,
        UUID departmentId,
        UUID primaryZoneId,
        boolean active
) {
}
