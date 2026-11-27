package com.fieldops.organisation;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MembershipRepository extends JpaRepository<Membership, UUID> {

    @Query("""
            SELECT m FROM Membership m
            JOIN FETCH m.user u
            JOIN FETCH m.organisation o
            WHERE LOWER(u.email) = LOWER(:email) AND u.active = true AND m.active = true
            ORDER BY m.createdAt ASC
            """)
    List<Membership> findActiveByUserEmail(@Param("email") String email);

    @Query("""
            SELECT m FROM Membership m
            JOIN FETCH m.user u
            JOIN FETCH m.organisation o
            WHERE m.id = :membershipId AND m.organisation.id = :organisationId
            """)
    Optional<Membership> findByIdAndOrganisationId(@Param("membershipId") UUID membershipId,
                                                   @Param("organisationId") UUID organisationId);

    @Query("""
            SELECT m FROM Membership m
            JOIN FETCH m.user u
            WHERE m.organisation.id = :organisationId
            ORDER BY m.role ASC, u.fullName ASC
            """)
    List<Membership> findAllByOrganisationId(@Param("organisationId") UUID organisationId);

    boolean existsByOrganisationIdAndUserId(UUID organisationId, UUID userId);

    long countByOrganisationIdAndRoleAndActiveTrue(UUID organisationId, Role role);
}
