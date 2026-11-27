package com.fieldops.organisation;

import com.fieldops.workorder.WorkOrderPriority;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class OrganisationDtos {

    private OrganisationDtos() {}

    public record OrganisationResponse(
            UUID id,
            String name,
            WorkOrderPriority defaultPriority,
            int defaultDueDays,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static OrganisationResponse from(Organisation org) {
            return new OrganisationResponse(
                    org.getId(),
                    org.getName(),
                    org.getDefaultPriority(),
                    org.getDefaultDueDays(),
                    org.getCreatedAt(),
                    org.getUpdatedAt()
            );
        }
    }

    public record UpdateOrganisationRequest(
            @Size(max = 120, message = "Organisation name must be at most 120 characters")
            String name,

            WorkOrderPriority defaultPriority,

            @Min(value = 1, message = "Default due days must be at least 1")
            @Max(value = 365, message = "Default due days must be at most 365")
            Integer defaultDueDays
    ) {}

    public record MemberResponse(
            UUID membershipId,
            UUID userId,
            String email,
            String fullName,
            Role role,
            boolean active,
            Instant createdAt
    ) {
        public static MemberResponse from(Membership m) {
            return new MemberResponse(
                    m.getId(),
                    m.getUser().getId(),
                    m.getUser().getEmail(),
                    m.getUser().getFullName(),
                    m.getRole(),
                    m.isActive(),
                    m.getCreatedAt()
            );
        }
    }

    public record CreateMemberRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 120)
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Invalid email format")
            @Size(max = 255)
            String email,

            @NotBlank(message = "Temporary password is required")
            @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
            String password,

            @NotNull(message = "Role is required")
            Role role
    ) {}

    public record UpdateMemberRequest(
            Role role,
            Boolean active
    ) {}
}
