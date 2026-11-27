package com.fieldops.organisation;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/organisations/current")
public class OrganisationController {

    private final OrganisationService organisationService;

    public OrganisationController(OrganisationService organisationService) {
        this.organisationService = organisationService;
    }

    @GetMapping
    public OrganisationDtos.OrganisationResponse getCurrent() {
        return organisationService.getCurrentOrganisation();
    }

    @PatchMapping
    @PreAuthorize("hasRole('ADMIN')")
    public OrganisationDtos.OrganisationResponse updateCurrent(
            @Valid @RequestBody OrganisationDtos.UpdateOrganisationRequest request
    ) {
        return organisationService.updateCurrentOrganisation(request);
    }

    @GetMapping("/members")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public List<OrganisationDtos.MemberResponse> listMembers() {
        return organisationService.listMembers();
    }

    @PostMapping("/members")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<OrganisationDtos.MemberResponse> addMember(
            @Valid @RequestBody OrganisationDtos.CreateMemberRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(organisationService.addMember(request));
    }

    @PatchMapping("/members/{memberId}")
    @PreAuthorize("hasRole('ADMIN')")
    public OrganisationDtos.MemberResponse updateMember(
            @PathVariable UUID memberId,
            @Valid @RequestBody OrganisationDtos.UpdateMemberRequest request
    ) {
        return organisationService.updateMember(memberId, request);
    }
}
