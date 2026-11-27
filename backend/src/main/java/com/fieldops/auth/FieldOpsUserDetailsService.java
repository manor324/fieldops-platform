package com.fieldops.auth;

import com.fieldops.organisation.Membership;
import com.fieldops.organisation.MembershipRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FieldOpsUserDetailsService implements UserDetailsService {

    private final MembershipRepository membershipRepository;

    public FieldOpsUserDetailsService(MembershipRepository membershipRepository) {
        this.membershipRepository = membershipRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        List<Membership> memberships = membershipRepository.findActiveByUserEmail(email);
        if (memberships.isEmpty()) {
            throw new UsernameNotFoundException("No active account found for email: " + email);
        }
        return new AuthenticatedMember(memberships.get(0));
    }
}
