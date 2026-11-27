package com.fieldops.organisation;

import com.fieldops.audit.AuditActionType;
import com.fieldops.audit.AuditService;
import com.fieldops.auth.TenantContext;
import com.fieldops.common.BadRequestException;
import com.fieldops.common.ConflictException;
import com.fieldops.common.ResourceNotFoundException;
import com.fieldops.user.User;
import com.fieldops.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OrganisationService {

    private final OrganisationRepository organisationRepository;
    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final TenantContext tenantContext;

    public OrganisationService(
            OrganisationRepository organisationRepository,
            MembershipRepository membershipRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService,
            TenantContext tenantContext
    ) {
        this.organisationRepository = organisationRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.tenantContext = tenantContext;
    }

    @Transactional(readOnly = true)
    public OrganisationDtos.OrganisationResponse getCurrentOrganisation() {
        UUID orgId = tenantContext.currentOrganisationId();
        Organisation org = organisationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organisation not found."));
        return OrganisationDtos.OrganisationResponse.from(org);
    }

    @Transactional
    public OrganisationDtos.OrganisationResponse updateCurrentOrganisation(
            OrganisationDtos.UpdateOrganisationRequest request
    ) {
        UUID orgId = tenantContext.currentOrganisationId();
        Organisation org = organisationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organisation not found."));

        if (request.name() != null) {
            String trimmed = request.name().trim();
            if (trimmed.isEmpty()) {
                throw new BadRequestException("Organisation name cannot be blank.");
            }
            org.setName(trimmed);
        }
        if (request.defaultPriority() != null) {
            org.setDefaultPriority(request.defaultPriority());
        }
        if (request.defaultDueDays() != null) {
            org.setDefaultDueDays(request.defaultDueDays());
        }

        org = organisationRepository.save(org);

        Membership actor = membershipRepository.findByIdAndOrganisationId(tenantContext.currentMembershipId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Membership not found."));

        auditService.record(
                org,
                actor,
                null,
                AuditActionType.ORGANISATION_UPDATED,
                "Updated organisation settings",
                Map.of(
                        "name", org.getName(),
                        "defaultPriority", org.getDefaultPriority().name(),
                        "defaultDueDays", org.getDefaultDueDays()
                )
        );

        return OrganisationDtos.OrganisationResponse.from(org);
    }

    @Transactional(readOnly = true)
    public List<OrganisationDtos.MemberResponse> listMembers() {
        UUID orgId = tenantContext.currentOrganisationId();
        return membershipRepository.findAllByOrganisationId(orgId)
                .stream()
                .map(OrganisationDtos.MemberResponse::from)
                .toList();
    }

    @Transactional
    public OrganisationDtos.MemberResponse addMember(OrganisationDtos.CreateMemberRequest request) {
        UUID orgId = tenantContext.currentOrganisationId();
        String normalizedEmail = request.email().trim().toLowerCase();

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("A user with this email already exists.");
        }

        Organisation org = organisationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organisation not found."));

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setFullName(request.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setActive(true);
        user = userRepository.save(user);

        Membership membership = new Membership();
        membership.setOrganisation(org);
        membership.setUser(user);
        membership.setRole(request.role());
        membership.setActive(true);
        membership = membershipRepository.save(membership);

        Membership actor = membershipRepository.findByIdAndOrganisationId(tenantContext.currentMembershipId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Membership not found."));

        auditService.record(
                org,
                actor,
                null,
                AuditActionType.MEMBER_ADDED,
                "Added member " + user.getFullName() + " (" + membership.getRole() + ")",
                Map.of("membershipId", membership.getId().toString(), "role", membership.getRole().name())
        );

        return OrganisationDtos.MemberResponse.from(membership);
    }

    @Transactional
    public OrganisationDtos.MemberResponse updateMember(UUID memberId, OrganisationDtos.UpdateMemberRequest request) {
        UUID orgId = tenantContext.currentOrganisationId();
        UUID currentMembershipId = tenantContext.currentMembershipId();

        Membership target = membershipRepository.findByIdAndOrganisationId(memberId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found."));

        boolean isSelf = target.getId().equals(currentMembershipId);
        if (isSelf && Boolean.FALSE.equals(request.active())) {
            throw new BadRequestException("You cannot deactivate your own membership.");
        }

        boolean losingAdmin = target.getRole() == Role.ADMIN && target.isActive()
                && ((request.role() != null && request.role() != Role.ADMIN) || Boolean.FALSE.equals(request.active()));
        if (losingAdmin && membershipRepository.countByOrganisationIdAndRoleAndActiveTrue(orgId, Role.ADMIN) <= 1) {
            throw new BadRequestException("An organisation must have at least one active administrator.");
        }

        if (request.role() != null) {
            target.setRole(request.role());
        }
        if (request.active() != null) {
            target.setActive(request.active());
        }

        target = membershipRepository.save(target);

        Membership actor = membershipRepository.findByIdAndOrganisationId(currentMembershipId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Membership not found."));

        auditService.record(
                actor.getOrganisation(),
                actor,
                null,
                AuditActionType.MEMBER_UPDATED,
                "Updated member " + target.getUser().getFullName(),
                Map.of(
                        "membershipId", target.getId().toString(),
                        "role", target.getRole().name(),
                        "active", target.isActive()
                )
        );

        return OrganisationDtos.MemberResponse.from(target);
    }
}
