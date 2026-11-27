package com.fieldops.user;

import com.fieldops.auth.AuthenticatedMember;
import com.fieldops.auth.TenantContext;
import com.fieldops.common.BadRequestException;
import com.fieldops.common.ResourceNotFoundException;
import com.fieldops.organisation.Membership;
import com.fieldops.organisation.MembershipRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final MembershipRepository membershipRepository;
    private final PasswordEncoder passwordEncoder;
    private final TenantContext tenantContext;

    public ProfileService(
            UserRepository userRepository,
            MembershipRepository membershipRepository,
            PasswordEncoder passwordEncoder,
            TenantContext tenantContext
    ) {
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.passwordEncoder = passwordEncoder;
        this.tenantContext = tenantContext;
    }

    @Transactional(readOnly = true)
    public ProfileDtos.ProfileResponse getProfile() {
        AuthenticatedMember current = tenantContext.requireCurrentMember();
        Membership membership = membershipRepository
                .findByIdAndOrganisationId(current.getMembershipId(), current.getOrganisationId())
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found."));
        return toResponse(membership);
    }

    @Transactional
    public ProfileDtos.ProfileResponse updateProfile(ProfileDtos.UpdateProfileRequest request) {
        AuthenticatedMember current = tenantContext.requireCurrentMember();
        Membership membership = membershipRepository
                .findByIdAndOrganisationId(current.getMembershipId(), current.getOrganisationId())
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found."));
        User user = membership.getUser();

        if (request.fullName() != null) {
            String trimmed = request.fullName().trim();
            if (trimmed.isEmpty()) {
                throw new BadRequestException("Full name cannot be blank.");
            }
            user.setFullName(trimmed);
        }

        if (request.newPassword() != null && !request.newPassword().isBlank()) {
            if (request.currentPassword() == null
                    || !passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
                throw new BadRequestException("Current password is incorrect.");
            }
            user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        }

        userRepository.save(user);
        return toResponse(membership);
    }

    private ProfileDtos.ProfileResponse toResponse(Membership membership) {
        return new ProfileDtos.ProfileResponse(
                membership.getUser().getId(),
                membership.getId(),
                membership.getOrganisation().getId(),
                membership.getOrganisation().getName(),
                membership.getUser().getEmail(),
                membership.getUser().getFullName(),
                membership.getRole()
        );
    }
}
