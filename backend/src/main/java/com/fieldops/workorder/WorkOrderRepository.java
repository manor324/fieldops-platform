package com.fieldops.workorder;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface WorkOrderRepository extends JpaRepository<WorkOrder, UUID>, JpaSpecificationExecutor<WorkOrder> {

    @Query("""
            SELECT w FROM WorkOrder w
            JOIN FETCH w.category
            JOIN FETCH w.createdByMembership cbm
            JOIN FETCH cbm.user
            LEFT JOIN FETCH w.assignedToMembership atm
            LEFT JOIN FETCH atm.user
            WHERE w.id = :id AND w.organisation.id = :organisationId
            """)
    Optional<WorkOrder> findByIdAndOrganisationId(@Param("id") UUID id,
                                                  @Param("organisationId") UUID organisationId);

    long countByOrganisationId(UUID organisationId);

    long countByOrganisationIdAndStatus(UUID organisationId, WorkOrderStatus status);

    @Query("""
            SELECT COUNT(w) FROM WorkOrder w
            WHERE w.organisation.id = :organisationId
              AND w.dueDate IS NOT NULL
              AND w.dueDate < :today
              AND w.status NOT IN ('COMPLETED', 'CANCELLED')
            """)
    long countOverdueByOrganisationId(@Param("organisationId") UUID organisationId,
                                      @Param("today") LocalDate today);
}
