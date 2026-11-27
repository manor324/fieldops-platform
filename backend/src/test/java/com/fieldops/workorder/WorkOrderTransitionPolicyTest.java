package com.fieldops.workorder;

import com.fieldops.common.BadRequestException;
import com.fieldops.common.ForbiddenException;
import com.fieldops.organisation.Role;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkOrderTransitionPolicyTest {

    private final WorkOrderTransitionPolicy policy = new WorkOrderTransitionPolicy();

    @Test
    void allowsPermittedManagerTransitions() {
        policy.validateTransition(WorkOrderStatus.OPEN, WorkOrderStatus.ASSIGNED, Role.MANAGER);
        policy.validateTransition(WorkOrderStatus.OPEN, WorkOrderStatus.CANCELLED, Role.ADMIN);
        policy.validateTransition(WorkOrderStatus.ASSIGNED, WorkOrderStatus.IN_PROGRESS, Role.MANAGER);
        policy.validateTransition(WorkOrderStatus.IN_PROGRESS, WorkOrderStatus.BLOCKED, Role.MANAGER);
        policy.validateTransition(WorkOrderStatus.BLOCKED, WorkOrderStatus.IN_PROGRESS, Role.MANAGER);
        policy.validateTransition(WorkOrderStatus.IN_PROGRESS, WorkOrderStatus.COMPLETED, Role.MANAGER);
    }

    @Test
    void rejectsInvalidStateMachineJumps() {
        assertThatThrownBy(() -> policy.validateTransition(WorkOrderStatus.OPEN, WorkOrderStatus.COMPLETED, Role.ADMIN))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> policy.validateTransition(WorkOrderStatus.COMPLETED, WorkOrderStatus.OPEN, Role.ADMIN))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> policy.validateTransition(WorkOrderStatus.CANCELLED, WorkOrderStatus.IN_PROGRESS, Role.ADMIN))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void enforcesStaffTransitionRestrictions() {
        policy.validateTransition(WorkOrderStatus.ASSIGNED, WorkOrderStatus.IN_PROGRESS, Role.STAFF);
        policy.validateTransition(WorkOrderStatus.IN_PROGRESS, WorkOrderStatus.BLOCKED, Role.STAFF);
        policy.validateTransition(WorkOrderStatus.IN_PROGRESS, WorkOrderStatus.COMPLETED, Role.STAFF);
        policy.validateTransition(WorkOrderStatus.BLOCKED, WorkOrderStatus.IN_PROGRESS, Role.STAFF);

        assertThatThrownBy(() -> policy.validateTransition(WorkOrderStatus.IN_PROGRESS, WorkOrderStatus.CANCELLED, Role.STAFF))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> policy.validateTransition(WorkOrderStatus.ASSIGNED, WorkOrderStatus.OPEN, Role.STAFF))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void returnsRoleScopedAllowedTransitions() {
        List<WorkOrderStatus> staffFromInProgress = policy.allowedTransitions(WorkOrderStatus.IN_PROGRESS, Role.STAFF);
        assertThat(staffFromInProgress).containsExactlyInAnyOrder(WorkOrderStatus.BLOCKED, WorkOrderStatus.COMPLETED);

        List<WorkOrderStatus> managerFromInProgress = policy.allowedTransitions(WorkOrderStatus.IN_PROGRESS, Role.MANAGER);
        assertThat(managerFromInProgress).containsExactlyInAnyOrder(
                WorkOrderStatus.BLOCKED, WorkOrderStatus.COMPLETED, WorkOrderStatus.CANCELLED
        );
    }
}
