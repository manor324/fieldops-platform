package com.fieldops.workorder;

import com.fieldops.common.BadRequestException;
import com.fieldops.common.ForbiddenException;
import com.fieldops.organisation.Role;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class WorkOrderTransitionPolicy {

    // 6-state lifecycle graph: COMPLETED and CANCELLED are terminal states
    private static final Map<WorkOrderStatus, Set<WorkOrderStatus>> ALLOWED_TRANSITIONS = Map.of(
            WorkOrderStatus.OPEN, Set.of(WorkOrderStatus.ASSIGNED, WorkOrderStatus.CANCELLED),
            WorkOrderStatus.ASSIGNED, Set.of(WorkOrderStatus.IN_PROGRESS, WorkOrderStatus.OPEN, WorkOrderStatus.CANCELLED),
            WorkOrderStatus.IN_PROGRESS, Set.of(WorkOrderStatus.BLOCKED, WorkOrderStatus.COMPLETED, WorkOrderStatus.CANCELLED),
            WorkOrderStatus.BLOCKED, Set.of(WorkOrderStatus.IN_PROGRESS, WorkOrderStatus.CANCELLED),
            WorkOrderStatus.COMPLETED, Set.of(),
            WorkOrderStatus.CANCELLED, Set.of()
    );

    private static final Map<WorkOrderStatus, Set<WorkOrderStatus>> STAFF_ALLOWED_TRANSITIONS = Map.of(
            WorkOrderStatus.ASSIGNED, Set.of(WorkOrderStatus.IN_PROGRESS),
            WorkOrderStatus.IN_PROGRESS, Set.of(WorkOrderStatus.BLOCKED, WorkOrderStatus.COMPLETED),
            WorkOrderStatus.BLOCKED, Set.of(WorkOrderStatus.IN_PROGRESS)
    );

    public void validateTransition(WorkOrderStatus current, WorkOrderStatus target, Role actorRole) {
        if (current == target) {
            throw new BadRequestException("Work order is already in status " + current + ".");
        }

        Set<WorkOrderStatus> validTargets = ALLOWED_TRANSITIONS.getOrDefault(current, Set.of());
        if (!validTargets.contains(target)) {
            throw new BadRequestException(
                    "Invalid status transition from " + current + " to " + target + "."
            );
        }

        if (actorRole == Role.STAFF) {
            Set<WorkOrderStatus> staffTargets = STAFF_ALLOWED_TRANSITIONS.getOrDefault(current, Set.of());
            if (!staffTargets.contains(target)) {
                throw new ForbiddenException("Staff members are not permitted to transition work orders to " + target + ".");
            }
        }
    }

    public List<WorkOrderStatus> allowedTransitions(WorkOrderStatus current, Role actorRole) {
        Set<WorkOrderStatus> targets = actorRole == Role.STAFF
                ? STAFF_ALLOWED_TRANSITIONS.getOrDefault(current, Set.of())
                : ALLOWED_TRANSITIONS.getOrDefault(current, Set.of());
        return targets.stream().sorted().toList();
    }
}
