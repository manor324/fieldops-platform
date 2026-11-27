package com.fieldops.category;

import com.fieldops.audit.AuditActionType;
import com.fieldops.audit.AuditService;
import com.fieldops.auth.TenantContext;
import com.fieldops.common.BadRequestException;
import com.fieldops.common.ConflictException;
import com.fieldops.common.ResourceNotFoundException;
import com.fieldops.organisation.Membership;
import com.fieldops.organisation.MembershipRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CategoryService {

    private final WorkOrderCategoryRepository categoryRepository;
    private final MembershipRepository membershipRepository;
    private final AuditService auditService;
    private final TenantContext tenantContext;

    public CategoryService(
            WorkOrderCategoryRepository categoryRepository,
            MembershipRepository membershipRepository,
            AuditService auditService,
            TenantContext tenantContext
    ) {
        this.categoryRepository = categoryRepository;
        this.membershipRepository = membershipRepository;
        this.auditService = auditService;
        this.tenantContext = tenantContext;
    }

    @Transactional(readOnly = true)
    public List<CategoryDtos.CategoryResponse> list(boolean includeInactive) {
        UUID orgId = tenantContext.currentOrganisationId();
        List<WorkOrderCategory> categories = includeInactive
                ? categoryRepository.findAllByOrganisationIdOrderByNameAsc(orgId)
                : categoryRepository.findAllByOrganisationIdAndActiveTrueOrderByNameAsc(orgId);
        return categories.stream().map(CategoryDtos.CategoryResponse::from).toList();
    }

    @Transactional
    public CategoryDtos.CategoryResponse create(CategoryDtos.CreateCategoryRequest request) {
        UUID orgId = tenantContext.currentOrganisationId();
        String name = request.name().trim();
        if (categoryRepository.existsByOrganisationIdAndNameIgnoreCase(orgId, name)) {
            throw new ConflictException("A category with that name already exists in this organisation.");
        }

        Membership actor = membershipRepository.findByIdAndOrganisationId(tenantContext.currentMembershipId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Membership not found"));

        WorkOrderCategory category = new WorkOrderCategory();
        category.setOrganisation(actor.getOrganisation());
        category.setName(name);
        category.setDescription(request.description() != null ? request.description().trim() : null);
        category.setActive(true);
        category = categoryRepository.save(category);

        auditService.record(
                actor.getOrganisation(),
                actor,
                null,
                AuditActionType.CATEGORY_CREATED,
                "Created category '" + category.getName() + "'",
                Map.of("categoryId", category.getId().toString(), "name", category.getName())
        );

        return CategoryDtos.CategoryResponse.from(category);
    }

    @Transactional
    public CategoryDtos.CategoryResponse update(UUID categoryId, CategoryDtos.UpdateCategoryRequest request) {
        UUID orgId = tenantContext.currentOrganisationId();
        WorkOrderCategory category = categoryRepository.findByIdAndOrganisationId(categoryId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));

        if (request.name() != null) {
            String trimmed = request.name().trim();
            if (trimmed.isEmpty()) {
                throw new BadRequestException("Category name cannot be blank.");
            }
            if (categoryRepository.existsByOrganisationIdAndNameIgnoreCaseAndIdNot(orgId, trimmed, categoryId)) {
                throw new ConflictException("A category with that name already exists in this organisation.");
            }
            category.setName(trimmed);
        }
        if (request.description() != null) {
            category.setDescription(request.description().trim());
        }
        if (request.active() != null) {
            category.setActive(request.active());
        }

        category = categoryRepository.save(category);

        Membership actor = membershipRepository.findByIdAndOrganisationId(tenantContext.currentMembershipId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Membership not found"));

        auditService.record(
                actor.getOrganisation(),
                actor,
                null,
                AuditActionType.CATEGORY_UPDATED,
                "Updated category '" + category.getName() + "'",
                Map.of("categoryId", category.getId().toString(), "active", category.isActive())
        );

        return CategoryDtos.CategoryResponse.from(category);
    }

    @Transactional
    public void delete(UUID categoryId) {
        UUID orgId = tenantContext.currentOrganisationId();
        WorkOrderCategory category = categoryRepository.findByIdAndOrganisationId(categoryId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));
        categoryRepository.delete(category);
        categoryRepository.flush();
    }
}
