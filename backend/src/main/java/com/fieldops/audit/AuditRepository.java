package com.fieldops.audit;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface AuditRepository extends JpaRepository<AuditEvent, UUID> {

    @Query("""
            SELECT a FROM AuditEvent a
            JOIN FETCH a.actorMembership am
            JOIN FETCH am.user u
            WHERE a.organisation.id = :organisationId
              AND a.workOrder.id = :workOrderId
            ORDER BY a.createdAt DESC
            """)
    List<AuditEvent> findByOrganisationIdAndWorkOrderId(@Param("organisationId") UUID organisationId,
                                                        @Param("workOrderId") UUID workOrderId);

    @Query("""
            SELECT a FROM AuditEvent a
            JOIN FETCH a.actorMembership am
            JOIN FETCH am.user u
            LEFT JOIN FETCH a.workOrder wo
            WHERE a.organisation.id = :organisationId
            ORDER BY a.createdAt DESC
            """)
    List<AuditEvent> findRecentByOrganisationId(@Param("organisationId") UUID organisationId, Pageable pageable);
}
