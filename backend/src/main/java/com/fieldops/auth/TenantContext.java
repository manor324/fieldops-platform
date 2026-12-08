package com.fieldops.auth;

import com.fieldops.organisation.Role;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class TenantContext {

    // Tenant identity is always derived from the authenticated session's Membership, never from request parameters.
    public AuthenticatedMember requireCurrentMember() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedMember member)) {
            throw new AuthenticationCredentialsNotFoundException("No authenticated organisation member in security context.");
        }
        return member;
    }

    public UUID currentOrganisationId() {
        return requireCurrentMember().getOrganisationId();
    }

    public UUID currentMembershipId() {
        return requireCurrentMember().getMembershipId();
    }

    public Role currentRole() {
        return requireCurrentMember().getRole();
    }
}
