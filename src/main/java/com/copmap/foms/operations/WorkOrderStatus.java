package com.copmap.foms.operations;

import java.util.List;

public enum WorkOrderStatus {
    CREATED,
    ASSIGNED,
    IN_PROGRESS,
    ON_HOLD,
    PENDING_VERIFICATION,
    REOPENED,
    VERIFIED_CLOSED;

    public List<WorkOrderStatus> allowedTransitions() {
        return switch (this) {
            case CREATED -> List.of(ASSIGNED);
            case ASSIGNED -> List.of(IN_PROGRESS, CREATED);
            case IN_PROGRESS -> List.of(PENDING_VERIFICATION, ON_HOLD);
            case ON_HOLD -> List.of(IN_PROGRESS);
            case PENDING_VERIFICATION -> List.of(VERIFIED_CLOSED, REOPENED);
            case REOPENED -> List.of(IN_PROGRESS);
            case VERIFIED_CLOSED -> List.of();
        };
    }

    public boolean canTransitionTo(WorkOrderStatus target) {
        return allowedTransitions().contains(target);
    }
}
