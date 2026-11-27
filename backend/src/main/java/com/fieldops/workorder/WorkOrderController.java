package com.fieldops.workorder;

import com.fieldops.audit.AuditService;
import com.fieldops.common.PagedResponse;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/work-orders")
public class WorkOrderController {

    private final WorkOrderService workOrderService;

    public WorkOrderController(WorkOrderService workOrderService) {
        this.workOrderService = workOrderService;
    }

    @GetMapping
    public PagedResponse<WorkOrderDtos.WorkOrderResponse> list(
            @RequestParam(required = false) WorkOrderStatus status,
            @RequestParam(required = false) WorkOrderPriority priority,
            @RequestParam(required = false) UUID assignedToId,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueBefore,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueAfter,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return workOrderService.list(
                status, priority, assignedToId, categoryId, dueBefore, dueAfter, search, page, size, sortBy, sortDir
        );
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<WorkOrderDtos.WorkOrderResponse> create(
            @Valid @RequestBody WorkOrderDtos.CreateWorkOrderRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(workOrderService.create(request));
    }

    @GetMapping("/{id}")
    public WorkOrderDtos.WorkOrderResponse getById(@PathVariable UUID id) {
        return workOrderService.getById(id);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public WorkOrderDtos.WorkOrderResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody WorkOrderDtos.UpdateWorkOrderRequest request
    ) {
        return workOrderService.update(id, request);
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public WorkOrderDtos.WorkOrderResponse assign(
            @PathVariable UUID id,
            @Valid @RequestBody WorkOrderDtos.AssignWorkOrderRequest request
    ) {
        return workOrderService.assign(id, request);
    }

    @PostMapping("/{id}/transition")
    public WorkOrderDtos.WorkOrderResponse transition(
            @PathVariable UUID id,
            @Valid @RequestBody WorkOrderDtos.TransitionWorkOrderRequest request
    ) {
        return workOrderService.transition(id, request);
    }

    @GetMapping("/{id}/comments")
    public List<WorkOrderDtos.CommentResponse> listComments(@PathVariable UUID id) {
        return workOrderService.listComments(id);
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<WorkOrderDtos.CommentResponse> addComment(
            @PathVariable UUID id,
            @Valid @RequestBody WorkOrderDtos.CreateCommentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(workOrderService.addComment(id, request));
    }

    @GetMapping("/{id}/activities")
    public List<AuditService.AuditEventResponse> listActivities(@PathVariable UUID id) {
        return workOrderService.listActivities(id);
    }
}
