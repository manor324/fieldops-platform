package com.fieldops.user;

import com.fieldops.organisation.Role;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public final class ProfileDtos {

    private ProfileDtos() {}

    public record ProfileResponse(
            UUID userId,
            UUID membershipId,
            UUID organisationId,
            String organisationName,
            String email,
            String fullName,
            Role role
    ) {}

    public record UpdateProfileRequest(
            @Size(min = 1, max = 120, message = "Full name must be between 1 and 120 characters")
            String fullName,

            String currentPassword,

            @Size(min = 8, max = 100, message = "New password must be between 8 and 100 characters")
            String newPassword
    ) {}
}
