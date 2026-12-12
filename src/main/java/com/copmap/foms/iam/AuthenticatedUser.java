package com.copmap.foms.iam;

import java.util.UUID;

public record AuthenticatedUser(
        UUID userId,
        String email,
        Role role,
        UUID departmentId,
        UUID zoneId
) {
}
