package com.fieldops.category;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class CategoryDtos {

    private CategoryDtos() {}

    public record CreateCategoryRequest(
            @NotBlank(message = "Category name is required")
            @Size(max = 80, message = "Category name must be at most 80 characters")
            String name,

            @Size(max = 255, message = "Description must be at most 255 characters")
            String description
    ) {}

    public record UpdateCategoryRequest(
            @Size(max = 80, message = "Category name must be at most 80 characters")
            String name,

            @Size(max = 255, message = "Description must be at most 255 characters")
            String description,

            Boolean active
    ) {}

    public record CategoryResponse(
            UUID id,
            String name,
            String description,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static CategoryResponse from(WorkOrderCategory category) {
            return new CategoryResponse(
                    category.getId(),
                    category.getName(),
                    category.getDescription(),
                    category.isActive(),
                    category.getCreatedAt(),
                    category.getUpdatedAt()
            );
        }
    }
}
