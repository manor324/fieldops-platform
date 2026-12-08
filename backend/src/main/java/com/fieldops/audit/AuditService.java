package com.fieldops.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fieldops.organisation.Membership;
import com.fieldops.organisation.Organisation;
import com.fieldops.workorder.WorkOrder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditRepository auditRepository;
    private final ObjectMapper objectMapper;

    public AuditService(AuditRepository auditRepository, ObjectMapper objectMapper) {
        this.auditRepository = auditRepository;
        this.objectMapper = objectMapper;
    }

    public record AuditEventResponse(
            UUID id,
            UUID workOrderId,
            String workOrderTitle,
            UUID actorMembershipId,
            String actorName,
            AuditActionType actionType,
            String summary,
            String detailsJson,
            Instant createdAt
    ) {
        public static AuditEventResponse from(AuditEvent event) {
            return new AuditEventResponse(
                    event.getId(),
                    event.getWorkOrder() != null ? event.getWorkOrder().getId() : null,
                    event.getWorkOrder() != null ? event.getWorkOrder().getTitle() : null,
                    event.getActorMembership().getId(),
                    event.getActorMembership().getUser().getFullName(),
                    event.getActionType(),
                    event.getSummary(),
                    event.getDetailsJson(),
                    event.getCreatedAt()
            );
        }
    }

    @Transactional
    public void record(
            Organisation organisation,
            Membership actor,
            WorkOrder workOrder,
            AuditActionType actionType,
            String summary,
            Map<String, Object> details
    ) {
        AuditEvent event = new AuditEvent();
        event.setOrganisation(organisation);
        event.setActorMembership(actor);
        event.setWorkOrder(workOrder);
        event.setActionType(actionType);
        event.setSummary(summary);
        if (details != null && !details.isEmpty()) {
            try {
                event.setDetailsJson(objectMapper.writeValueAsString(details));
            } catch (JsonProcessingException e) {
                log.warn("Failed to serialize audit details for {}: {}", actionType, e.getMessage());
                event.setDetailsJson(null);
            }
        }
        auditRepository.save(event);
    }

    @Transactional(readOnly = true)
    public List<AuditEventResponse> listForWorkOrder(UUID organisationId, UUID workOrderId) {
        return auditRepository.findByOrganisationIdAndWorkOrderId(organisationId, workOrderId)
                .stream()
                .map(AuditEventResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AuditEventResponse> listRecentForOrganisation(UUID organisationId, int limit) {
        return auditRepository.findRecentByOrganisationId(organisationId, PageRequest.of(0, limit))
                .stream()
                .map(AuditEventResponse::from)
                .toList();
    }
}
