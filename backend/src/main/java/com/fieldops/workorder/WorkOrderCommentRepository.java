package com.fieldops.workorder;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface WorkOrderCommentRepository extends JpaRepository<WorkOrderComment, UUID> {

    @Query("""
            SELECT c FROM WorkOrderComment c
            JOIN FETCH c.authorMembership am
            JOIN FETCH am.user
            WHERE c.organisation.id = :organisationId
              AND c.workOrder.id = :workOrderId
            ORDER BY c.createdAt ASC
            """)
    List<WorkOrderComment> findAllByOrganisationIdAndWorkOrderId(@Param("organisationId") UUID organisationId,
                                                                 @Param("workOrderId") UUID workOrderId);
}
