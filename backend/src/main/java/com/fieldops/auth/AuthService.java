package com.fieldops.auth;

import com.fieldops.common.ConflictException;
import com.fieldops.organisation.Membership;
import com.fieldops.organisation.MembershipRepository;
import com.fieldops.organisation.Organisation;
import com.fieldops.organisation.OrganisationRepository;
import com.fieldops.organisation.Role;
import com.fieldops.user.User;
import com.fieldops.user.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final UserRepository userRepository;
    private final OrganisationRepository organisationRepository;
    private final MembershipRepository membershipRepository;
    private final PasswordEncoder passwordEncoder;
    private final TenantContext tenantContext;

    public AuthService(
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository,
            UserRepository userRepository,
            OrganisationRepository organisationRepository,
            MembershipRepository membershipRepository,
            PasswordEncoder passwordEncoder,
            TenantContext tenantContext
    ) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.userRepository = userRepository;
        this.organisationRepository = organisationRepository;
        this.membershipRepository = membershipRepository;
        this.passwordEncoder = passwordEncoder;
        this.tenantContext = tenantContext;
    }

    public AuthDtos.AuthUserResponse login(
            AuthDtos.LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim(), request.password())
        );

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        AuthenticatedMember member = (AuthenticatedMember) authentication.getPrincipal();
        return AuthDtos.AuthUserResponse.from(member);
    }

    @Transactional
    public AuthDtos.AuthUserResponse registerOrganisation(
            AuthDtos.RegisterOrganisationRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.");
        }

        Organisation organisation = new Organisation();
        organisation.setName(request.organisationName().trim());
        organisation = organisationRepository.save(organisation);

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setFullName(request.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setActive(true);
        user = userRepository.save(user);

        Membership membership = new Membership();
        membership.setOrganisation(organisation);
        membership.setUser(user);
        membership.setRole(Role.ADMIN);
        membership.setActive(true);
        membership = membershipRepository.save(membership);

        AuthenticatedMember principal = new AuthenticatedMember(membership);
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                principal, null, principal.getAuthorities()
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        return AuthDtos.AuthUserResponse.from(principal);
    }

    public void logout(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthUserResponse currentUser() {
        AuthenticatedMember current = tenantContext.requireCurrentMember();
        return membershipRepository.findByIdAndOrganisationId(current.getMembershipId(), current.getOrganisationId())
                .map(AuthenticatedMember::new)
                .map(AuthDtos.AuthUserResponse::from)
                .orElseGet(() -> AuthDtos.AuthUserResponse.from(current));
    }
}
