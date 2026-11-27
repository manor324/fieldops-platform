package com.fieldops.category;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkOrderCategoryRepository extends JpaRepository<WorkOrderCategory, UUID> {
    List<WorkOrderCategory> findAllByOrganisationIdOrderByNameAsc(UUID organisationId);
    List<WorkOrderCategory> findAllByOrganisationIdAndActiveTrueOrderByNameAsc(UUID organisationId);
    Optional<WorkOrderCategory> findByIdAndOrganisationId(UUID id, UUID organisationId);
    boolean existsByOrganisationIdAndNameIgnoreCase(UUID organisationId, String name);
    boolean existsByOrganisationIdAndNameIgnoreCaseAndIdNot(UUID organisationId, String name, UUID id);
}
