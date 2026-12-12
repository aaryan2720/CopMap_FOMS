package com.copmap.foms.shared.exception;

import java.util.List;

public class InvalidStateTransitionException extends RuntimeException {

    private final String currentState;
    private final String attemptedState;
    private final List<String> allowedTransitions;

    public InvalidStateTransitionException(String currentState, String attemptedState, List<String> allowedTransitions) {
        super("Invalid transition from '%s' to '%s'. Allowed: %s".formatted(currentState, attemptedState, allowedTransitions));
        this.currentState = currentState;
        this.attemptedState = attemptedState;
        this.allowedTransitions = allowedTransitions;
    }

    public String getCurrentState() {
        return currentState;
    }

    public String getAttemptedState() {
        return attemptedState;
    }

    public List<String> getAllowedTransitions() {
        return allowedTransitions;
    }
}
