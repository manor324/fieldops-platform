package com.fieldops.workorder;

import com.fieldops.organisation.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class WorkOrderDtos {

    private WorkOrderDtos() {}

    public record CreateWorkOrderRequest(
            @NotBlank(message = "Title is required")
            @Size(max = 160, message = "Title must be at most 160 characters")
            String title,

            @NotBlank(message = "Description is required")
            String description,

            @NotNull(message = "Category is required")
            UUID categoryId,

            WorkOrderPriority priority,

            @NotBlank(message = "Location is required")
            @Size(max = 200, message = "Location must be at most 200 characters")
            String location,

            LocalDate dueDate,

            UUID assignedToMembershipId
    ) {}

    public record UpdateWorkOrderRequest(
            @Size(max = 160, message = "Title must be at most 160 characters")
            String title,

            String description,

            UUID categoryId,

            WorkOrderPriority priority,

            @Size(max = 200, message = "Location must be at most 200 characters")
            String location,

            LocalDate dueDate,

            Long version
    ) {}

    public record AssignWorkOrderRequest(
            @NotNull(message = "Assignee membership ID is required")
            UUID assigneeMembershipId,

            Long version
    ) {}

    public record TransitionWorkOrderRequest(
            @NotNull(message = "Target status is required")
            WorkOrderStatus targetStatus,

            @Size(max = 500, message = "Note must be at most 500 characters")
            String note,

            Long version
    ) {}

    public record CreateCommentRequest(
            @NotBlank(message = "Comment body is required")
            @Size(max = 2000, message = "Comment must be at most 2000 characters")
            String body
    ) {}

    public record CommentResponse(
            UUID id,
            UUID authorMembershipId,
            String authorName,
            String body,
            Instant createdAt
    ) {
        public static CommentResponse from(WorkOrderComment comment) {
            return new CommentResponse(
                    comment.getId(),
                    comment.getAuthorMembership().getId(),
                    comment.getAuthorMembership().getUser().getFullName(),
                    comment.getBody(),
                    comment.getCreatedAt()
            );
        }
    }

    public record WorkOrderResponse(
            UUID id,
            String title,
            String description,
            UUID categoryId,
            String categoryName,
            WorkOrderPriority priority,
            WorkOrderStatus status,
            String location,
            LocalDate dueDate,
            UUID createdByMembershipId,
            String createdByName,
            UUID assignedToMembershipId,
            String assignedToName,
            long version,
            Instant createdAt,
            Instant updatedAt,
            List<WorkOrderStatus> allowedTransitions
    ) {
        public static WorkOrderResponse from(
                WorkOrder wo,
                Role viewerRole,
                WorkOrderTransitionPolicy transitionPolicy
        ) {
            return new WorkOrderResponse(
                    wo.getId(),
                    wo.getTitle(),
                    wo.getDescription(),
                    wo.getCategory().getId(),
                    wo.getCategory().getName(),
                    wo.getPriority(),
                    wo.getStatus(),
                    wo.getLocation(),
                    wo.getDueDate(),
                    wo.getCreatedByMembership().getId(),
                    wo.getCreatedByMembership().getUser().getFullName(),
                    wo.getAssignedToMembership() != null ? wo.getAssignedToMembership().getId() : null,
                    wo.getAssignedToMembership() != null ? wo.getAssignedToMembership().getUser().getFullName() : null,
                    wo.getVersion(),
                    wo.getCreatedAt(),
                    wo.getUpdatedAt(),
                    transitionPolicy.allowedTransitions(wo.getStatus(), viewerRole)
            );
        }
    }
}
