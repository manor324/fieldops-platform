package com.fieldops.auth;

import com.fieldops.organisation.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Invalid email format")
            String email,

            @NotBlank(message = "Password is required")
            String password
    ) {}

    public record RegisterOrganisationRequest(
            @NotBlank(message = "Organisation name is required")
            @Size(max = 120, message = "Organisation name must be at most 120 characters")
            String organisationName,

            @NotBlank(message = "Full name is required")
            @Size(max = 120, message = "Full name must be at most 120 characters")
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Invalid email format")
            @Size(max = 255)
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
            String password
    ) {}

    public record AuthUserResponse(
            UUID userId,
            UUID membershipId,
            UUID organisationId,
            String organisationName,
            String email,
            String fullName,
            Role role
    ) {
        public static AuthUserResponse from(AuthenticatedMember member) {
            return new AuthUserResponse(
                    member.getUserId(),
                    member.getMembershipId(),
                    member.getOrganisationId(),
                    member.getOrganisationName(),
                    member.getEmail(),
                    member.getFullName(),
                    member.getRole()
            );
        }
    }
}
