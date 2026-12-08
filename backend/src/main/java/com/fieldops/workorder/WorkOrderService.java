package com.fieldops.workorder;

import com.fieldops.audit.AuditActionType;
import com.fieldops.audit.AuditService;
import com.fieldops.auth.AuthenticatedMember;
import com.fieldops.auth.TenantContext;
import com.fieldops.category.WorkOrderCategory;
import com.fieldops.category.WorkOrderCategoryRepository;
import com.fieldops.common.BadRequestException;
import com.fieldops.common.ForbiddenException;
import com.fieldops.common.PagedResponse;
import com.fieldops.common.ResourceNotFoundException;
import com.fieldops.organisation.Membership;
import com.fieldops.organisation.MembershipRepository;
import com.fieldops.organisation.Organisation;
import com.fieldops.organisation.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class WorkOrderService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "createdAt", "updatedAt", "dueDate", "priority", "status", "title"
    );

    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderCommentRepository commentRepository;
    private final WorkOrderCategoryRepository categoryRepository;
    private final MembershipRepository membershipRepository;
    private final WorkOrderTransitionPolicy transitionPolicy;
    private final AuditService auditService;
    private final TenantContext tenantContext;

    public WorkOrderService(
            WorkOrderRepository workOrderRepository,
            WorkOrderCommentRepository commentRepository,
            WorkOrderCategoryRepository categoryRepository,
            MembershipRepository membershipRepository,
            WorkOrderTransitionPolicy transitionPolicy,
            AuditService auditService,
            TenantContext tenantContext
    ) {
        this.workOrderRepository = workOrderRepository;
        this.commentRepository = commentRepository;
        this.categoryRepository = categoryRepository;
        this.membershipRepository = membershipRepository;
        this.transitionPolicy = transitionPolicy;
        this.auditService = auditService;
        this.tenantContext = tenantContext;
    }

    @Transactional(readOnly = true)
    public PagedResponse<WorkOrderDtos.WorkOrderResponse> list(
            WorkOrderStatus status,
            WorkOrderPriority priority,
            UUID assignedToId,
            UUID categoryId,
            LocalDate dueBefore,
            LocalDate dueAfter,
            String search,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        AuthenticatedMember current = tenantContext.requireCurrentMember();
        UUID orgId = current.getOrganisationId();

        UUID effectiveAssignee = current.getRole() == Role.STAFF
                ? current.getMembershipId()
                : assignedToId;

        String safeSort = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(Math.max(1, size), 100),
                Sort.by(direction, safeSort)
        );

        Specification<WorkOrder> spec = WorkOrderSpecifications.buildFilter(
                orgId, status, priority, effectiveAssignee, categoryId, dueBefore, dueAfter, search
        );

        Page<WorkOrder> result = workOrderRepository.findAll(spec, pageable);
        return PagedResponse.from(result, wo -> WorkOrderDtos.WorkOrderResponse.from(wo, current.getRole(), transitionPolicy));
    }

    @Transactional(readOnly = true)
    public WorkOrderDtos.WorkOrderResponse getById(UUID workOrderId) {
        AuthenticatedMember current = tenantContext.requireCurrentMember();
        WorkOrder wo = loadAndAuthorizeRead(workOrderId, current);
        return WorkOrderDtos.WorkOrderResponse.from(wo, current.getRole(), transitionPolicy);
    }

    @Transactional
    public WorkOrderDtos.WorkOrderResponse create(WorkOrderDtos.CreateWorkOrderRequest request) {
        AuthenticatedMember current = tenantContext.requireCurrentMember();
        UUID orgId = current.getOrganisationId();

        Membership actor = membershipRepository.findByIdAndOrganisationId(current.getMembershipId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Membership not found."));
        Organisation org = actor.getOrganisation();

        WorkOrderCategory category = categoryRepository.findByIdAndOrganisationId(request.categoryId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));
        if (!category.isActive()) {
            throw new BadRequestException("Cannot create a work order with an inactive category.");
        }

        WorkOrder wo = new WorkOrder();
        wo.setOrganisation(org);
        wo.setCategory(category);
        wo.setCreatedByMembership(actor);
        wo.setTitle(request.title().trim());
        wo.setDescription(request.description().trim());
        wo.setPriority(request.priority() != null ? request.priority() : org.getDefaultPriority());
        wo.setLocation(request.location().trim());
        wo.setDueDate(request.dueDate() != null ? request.dueDate() : LocalDate.now().plusDays(org.getDefaultDueDays()));

        if (request.assignedToMembershipId() != null) {
            Membership assignee = loadActiveMemberInOrg(request.assignedToMembershipId(), orgId);
            wo.setAssignedToMembership(assignee);
            wo.setStatus(WorkOrderStatus.ASSIGNED);
        } else {
            wo.setStatus(WorkOrderStatus.OPEN);
        }

        wo = workOrderRepository.save(wo);

        auditService.record(
                org,
                actor,
                wo,
                AuditActionType.WORK_ORDER_CREATED,
                "Created work order '" + wo.getTitle() + "'",
                Map.of("priority", wo.getPriority().name(), "status", wo.getStatus().name())
        );

        return WorkOrderDtos.WorkOrderResponse.from(wo, current.getRole(), transitionPolicy);
    }

    @Transactional
    public WorkOrderDtos.WorkOrderResponse update(UUID workOrderId, WorkOrderDtos.UpdateWorkOrderRequest request) {
        AuthenticatedMember current = tenantContext.requireCurrentMember();
        UUID orgId = current.getOrganisationId();

        WorkOrder wo = workOrderRepository.findByIdAndOrganisationId(workOrderId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Work order not found."));

        // Enforce optimistic lock check when caller provides its observed entity version
        if (request.version() != null && !request.version().equals(wo.getVersion())) {
            throw new ObjectOptimisticLockingFailureException(WorkOrder.class, wo.getId());
        }

        if (wo.getStatus() == WorkOrderStatus.COMPLETED || wo.getStatus() == WorkOrderStatus.CANCELLED) {
            throw new BadRequestException("Cannot edit a closed or cancelled work order.");
        }

        Map<String, Object> changes = new LinkedHashMap<>();

        if (request.title() != null) {
            String trimmed = request.title().trim();
            if (trimmed.isEmpty()) {
                throw new BadRequestException("Title cannot be blank.");
            }
            if (!trimmed.equals(wo.getTitle())) {
                changes.put("title", trimmed);
                wo.setTitle(trimmed);
            }
        }
        if (request.description() != null) {
            String trimmed = request.description().trim();
            if (trimmed.isEmpty()) {
                throw new BadRequestException("Description cannot be blank.");
            }
            if (!trimmed.equals(wo.getDescription())) {
                changes.put("descriptionUpdated", true);
                wo.setDescription(trimmed);
            }
        }
        if (request.categoryId() != null && !request.categoryId().equals(wo.getCategory().getId())) {
            WorkOrderCategory category = categoryRepository.findByIdAndOrganisationId(request.categoryId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found."));
            if (!category.isActive()) {
                throw new BadRequestException("Cannot assign an inactive category.");
            }
            changes.put("category", category.getName());
            wo.setCategory(category);
        }
        if (request.priority() != null && request.priority() != wo.getPriority()) {
            changes.put("priorityFrom", wo.getPriority().name());
            changes.put("priorityTo", request.priority().name());
            wo.setPriority(request.priority());
        }
        if (request.location() != null) {
            String trimmed = request.location().trim();
            if (trimmed.isEmpty()) {
                throw new BadRequestException("Location cannot be blank.");
            }
            if (!trimmed.equals(wo.getLocation())) {
                changes.put("location", trimmed);
                wo.setLocation(trimmed);
            }
        }
        if (request.dueDate() != null && !request.dueDate().equals(wo.getDueDate())) {
            changes.put("dueDate", request.dueDate().toString());
            wo.setDueDate(request.dueDate());
        }

        wo = workOrderRepository.save(wo);

        if (!changes.isEmpty()) {
            Membership actor = membershipRepository.findByIdAndOrganisationId(current.getMembershipId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Membership not found."));
            auditService.record(
                    actor.getOrganisation(),
                    actor,
                    wo,
                    AuditActionType.WORK_ORDER_UPDATED,
                    "Updated work order details",
                    changes
            );
        }

        return WorkOrderDtos.WorkOrderResponse.from(wo, current.getRole(), transitionPolicy);
    }

    @Transactional
    public WorkOrderDtos.WorkOrderResponse assign(UUID workOrderId, WorkOrderDtos.AssignWorkOrderRequest request) {
        AuthenticatedMember current = tenantContext.requireCurrentMember();
        UUID orgId = current.getOrganisationId();

        WorkOrder wo = workOrderRepository.findByIdAndOrganisationId(workOrderId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Work order not found."));

        // Enforce optimistic lock check when caller provides its observed entity version
        if (request.version() != null && !request.version().equals(wo.getVersion())) {
            throw new ObjectOptimisticLockingFailureException(WorkOrder.class, wo.getId());
        }

        if (wo.getStatus() == WorkOrderStatus.COMPLETED || wo.getStatus() == WorkOrderStatus.CANCELLED) {
            throw new BadRequestException("Cannot assign a completed or cancelled work order.");
        }

        Membership assignee = loadActiveMemberInOrg(request.assigneeMembershipId(), orgId);
        Membership actor = membershipRepository.findByIdAndOrganisationId(current.getMembershipId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Membership not found."));

        WorkOrderStatus previousStatus = wo.getStatus();
        wo.setAssignedToMembership(assignee);
        if (previousStatus == WorkOrderStatus.OPEN) {
            wo.setStatus(WorkOrderStatus.ASSIGNED);
        }

        wo = workOrderRepository.save(wo);

        auditService.record(
                actor.getOrganisation(),
                actor,
                wo,
                AuditActionType.WORK_ORDER_ASSIGNED,
                "Assigned work order to " + assignee.getUser().getFullName(),
                Map.of(
                        "assigneeMembershipId", assignee.getId().toString(),
                        "assigneeName", assignee.getUser().getFullName(),
                        "statusFrom", previousStatus.name(),
                        "statusTo", wo.getStatus().name()
                )
        );

        return WorkOrderDtos.WorkOrderResponse.from(wo, current.getRole(), transitionPolicy);
    }

    @Transactional
    public WorkOrderDtos.WorkOrderResponse transition(
            UUID workOrderId,
            WorkOrderDtos.TransitionWorkOrderRequest request
    ) {
        AuthenticatedMember current = tenantContext.requireCurrentMember();
        UUID orgId = current.getOrganisationId();

        WorkOrder wo = loadAndAuthorizeRead(workOrderId, current);
        if (request.version() != null && !request.version().equals(wo.getVersion())) {
            throw new ObjectOptimisticLockingFailureException(WorkOrder.class, wo.getId());
        }
        WorkOrderStatus previousStatus = wo.getStatus();
        WorkOrderStatus targetStatus = request.targetStatus();

        transitionPolicy.validateTransition(previousStatus, targetStatus, current.getRole());

        if (targetStatus == WorkOrderStatus.ASSIGNED && wo.getAssignedToMembership() == null) {
            throw new BadRequestException("Cannot transition to ASSIGNED without an assigned employee.");
        }
        if (targetStatus == WorkOrderStatus.OPEN) {
            wo.setAssignedToMembership(null);
        }

        wo.setStatus(targetStatus);
        wo = workOrderRepository.save(wo);

        Membership actor = membershipRepository.findByIdAndOrganisationId(current.getMembershipId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Membership not found."));

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("from", previousStatus.name());
        details.put("to", targetStatus.name());
        if (request.note() != null && !request.note().isBlank()) {
            details.put("note", request.note().trim());
        }

        auditService.record(
                actor.getOrganisation(),
                actor,
                wo,
                AuditActionType.WORK_ORDER_STATUS_CHANGED,
                "Changed status from " + previousStatus + " to " + targetStatus,
                details
        );

        return WorkOrderDtos.WorkOrderResponse.from(wo, current.getRole(), transitionPolicy);
    }

    @Transactional(readOnly = true)
    public List<WorkOrderDtos.CommentResponse> listComments(UUID workOrderId) {
        AuthenticatedMember current = tenantContext.requireCurrentMember();
        loadAndAuthorizeRead(workOrderId, current);
        return commentRepository.findAllByOrganisationIdAndWorkOrderId(current.getOrganisationId(), workOrderId)
                .stream()
                .map(WorkOrderDtos.CommentResponse::from)
                .toList();
    }

    @Transactional
    public WorkOrderDtos.CommentResponse addComment(UUID workOrderId, WorkOrderDtos.CreateCommentRequest request) {
        AuthenticatedMember current = tenantContext.requireCurrentMember();
        UUID orgId = current.getOrganisationId();

        WorkOrder wo = loadAndAuthorizeRead(workOrderId, current);
        Membership actor = membershipRepository.findByIdAndOrganisationId(current.getMembershipId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Membership not found."));

        WorkOrderComment comment = new WorkOrderComment();
        comment.setOrganisation(actor.getOrganisation());
        comment.setWorkOrder(wo);
        comment.setAuthorMembership(actor);
        comment.setBody(request.body().trim());
        comment = commentRepository.save(comment);

        auditService.record(
                actor.getOrganisation(),
                actor,
                wo,
                AuditActionType.WORK_ORDER_COMMENT_ADDED,
                "Added a comment",
                Map.of("commentId", comment.getId().toString())
        );

        return WorkOrderDtos.CommentResponse.from(comment);
    }

    @Transactional(readOnly = true)
    public List<AuditService.AuditEventResponse> listActivities(UUID workOrderId) {
        AuthenticatedMember current = tenantContext.requireCurrentMember();
        loadAndAuthorizeRead(workOrderId, current);
        return auditService.listForWorkOrder(current.getOrganisationId(), workOrderId);
    }

    private WorkOrder loadAndAuthorizeRead(UUID workOrderId, AuthenticatedMember current) {
        WorkOrder wo = workOrderRepository.findByIdAndOrganisationId(workOrderId, current.getOrganisationId())
                .orElseThrow(() -> new ResourceNotFoundException("Work order not found."));
        if (current.getRole() == Role.STAFF) {
            if (wo.getAssignedToMembership() == null
                    || !wo.getAssignedToMembership().getId().equals(current.getMembershipId())) {
                throw new ForbiddenException("You do not have access to this work order.");
            }
        }
        return wo;
    }

    private Membership loadActiveMemberInOrg(UUID membershipId, UUID orgId) {
        Membership member = membershipRepository.findByIdAndOrganisationId(membershipId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignee member not found in this organisation."));
        if (!member.isActive() || !member.getUser().isActive()) {
            throw new BadRequestException("Cannot assign work order to an inactive member.");
        }
        return member;
    }
}
