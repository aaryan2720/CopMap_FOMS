package com.copmap.foms.operations;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WorkOrderStateMachineTest {

    @Test
    void allowsHappyPathLifecycleTransitions() {
        assertThat(WorkOrderStatus.CREATED.canTransitionTo(WorkOrderStatus.ASSIGNED)).isTrue();
        assertThat(WorkOrderStatus.ASSIGNED.canTransitionTo(WorkOrderStatus.IN_PROGRESS)).isTrue();
        assertThat(WorkOrderStatus.IN_PROGRESS.canTransitionTo(WorkOrderStatus.PENDING_VERIFICATION)).isTrue();
        assertThat(WorkOrderStatus.PENDING_VERIFICATION.canTransitionTo(WorkOrderStatus.VERIFIED_CLOSED)).isTrue();
    }

    @Test
    void rejectsIllegalTransitions() {
        assertThat(WorkOrderStatus.CREATED.canTransitionTo(WorkOrderStatus.VERIFIED_CLOSED)).isFalse();
        assertThat(WorkOrderStatus.ASSIGNED.canTransitionTo(WorkOrderStatus.PENDING_VERIFICATION)).isFalse();
        assertThat(WorkOrderStatus.VERIFIED_CLOSED.allowedTransitions()).isEmpty();
    }

    @Test
    void allowsHoldAndReopenFlows() {
        assertThat(WorkOrderStatus.IN_PROGRESS.canTransitionTo(WorkOrderStatus.ON_HOLD)).isTrue();
        assertThat(WorkOrderStatus.ON_HOLD.canTransitionTo(WorkOrderStatus.IN_PROGRESS)).isTrue();
        assertThat(WorkOrderStatus.PENDING_VERIFICATION.canTransitionTo(WorkOrderStatus.REOPENED)).isTrue();
        assertThat(WorkOrderStatus.REOPENED.canTransitionTo(WorkOrderStatus.IN_PROGRESS)).isTrue();
    }
}
