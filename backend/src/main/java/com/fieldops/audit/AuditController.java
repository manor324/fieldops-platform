package com.fieldops.audit;

import com.fieldops.auth.TenantContext;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditService auditService;
    private final TenantContext tenantContext;

    public AuditController(AuditService auditService, TenantContext tenantContext) {
        this.auditService = auditService;
        this.tenantContext = tenantContext;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<AuditService.AuditEventResponse> listRecent(
            @RequestParam(defaultValue = "50") int limit
    ) {
        int safeLimit = Math.min(Math.max(1, limit), 200);
        return auditService.listRecentForOrganisation(tenantContext.currentOrganisationId(), safeLimit);
    }
}
