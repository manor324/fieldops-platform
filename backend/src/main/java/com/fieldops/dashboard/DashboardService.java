package com.fieldops.dashboard;

import com.fieldops.audit.AuditService;
import com.fieldops.auth.TenantContext;
import com.fieldops.workorder.WorkOrderRepository;
import com.fieldops.workorder.WorkOrderStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class DashboardService {

    private final WorkOrderRepository workOrderRepository;
    private final AuditService auditService;
    private final TenantContext tenantContext;

    public DashboardService(
            WorkOrderRepository workOrderRepository,
            AuditService auditService,
            TenantContext tenantContext
    ) {
        this.workOrderRepository = workOrderRepository;
        this.auditService = auditService;
        this.tenantContext = tenantContext;
    }

    public record DashboardSummaryResponse(
            long totalWorkOrders,
            long openWorkOrders,
            long assignedWorkOrders,
            long inProgressWorkOrders,
            long blockedWorkOrders,
            long completedWorkOrders,
            long cancelledWorkOrders,
            long overdueWorkOrders,
            List<AuditService.AuditEventResponse> recentActivities
    ) {}

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary() {
        UUID orgId = tenantContext.currentOrganisationId();
        return new DashboardSummaryResponse(
                workOrderRepository.countByOrganisationId(orgId),
                workOrderRepository.countByOrganisationIdAndStatus(orgId, WorkOrderStatus.OPEN),
                workOrderRepository.countByOrganisationIdAndStatus(orgId, WorkOrderStatus.ASSIGNED),
                workOrderRepository.countByOrganisationIdAndStatus(orgId, WorkOrderStatus.IN_PROGRESS),
                workOrderRepository.countByOrganisationIdAndStatus(orgId, WorkOrderStatus.BLOCKED),
                workOrderRepository.countByOrganisationIdAndStatus(orgId, WorkOrderStatus.COMPLETED),
                workOrderRepository.countByOrganisationIdAndStatus(orgId, WorkOrderStatus.CANCELLED),
                workOrderRepository.countOverdueByOrganisationId(orgId, LocalDate.now()),
                auditService.listRecentForOrganisation(orgId, 10)
        );
    }
}
