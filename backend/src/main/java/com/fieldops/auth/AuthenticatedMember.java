package com.fieldops.auth;

import com.fieldops.organisation.Membership;
import com.fieldops.organisation.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class AuthenticatedMember implements UserDetails {

    private final UUID userId;
    private final UUID membershipId;
    private final UUID organisationId;
    private final String organisationName;
    private final String email;
    private final String fullName;
    private final String passwordHash;
    private final Role role;
    private final boolean active;

    public AuthenticatedMember(Membership membership) {
        this.userId = membership.getUser().getId();
        this.membershipId = membership.getId();
        this.organisationId = membership.getOrganisation().getId();
        this.organisationName = membership.getOrganisation().getName();
        this.email = membership.getUser().getEmail();
        this.fullName = membership.getUser().getFullName();
        this.passwordHash = membership.getUser().getPasswordHash();
        this.role = membership.getRole();
        this.active = membership.isActive() && membership.getUser().isActive();
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getMembershipId() {
        return membershipId;
    }

    public UUID getOrganisationId() {
        return organisationId;
    }

    public String getOrganisationName() {
        return organisationName;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public Role getRole() {
        return role;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return active;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
