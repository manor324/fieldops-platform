package com.fieldops.workorder;

import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.UUID;

public final class WorkOrderSpecifications {

    private WorkOrderSpecifications() {}

    public static Specification<WorkOrder> buildFilter(
            UUID organisationId,
            WorkOrderStatus status,
            WorkOrderPriority priority,
            UUID assignedToMembershipId,
            UUID categoryId,
            LocalDate dueBefore,
            LocalDate dueAfter,
            String search
    ) {
        Specification<WorkOrder> spec = (root, query, cb) ->
                cb.equal(root.get("organisation").get("id"), organisationId);

        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (priority != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("priority"), priority));
        }
        if (assignedToMembershipId != null) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("assignedToMembership").get("id"), assignedToMembershipId));
        }
        if (categoryId != null) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("category").get("id"), categoryId));
        }
        if (dueBefore != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("dueDate"), dueBefore));
        }
        if (dueAfter != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("dueDate"), dueAfter));
        }
        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("title")), pattern),
                    cb.like(cb.lower(root.get("location")), pattern),
                    cb.like(cb.lower(root.get("description")), pattern)
            ));
        }

        return spec;
    }
}
