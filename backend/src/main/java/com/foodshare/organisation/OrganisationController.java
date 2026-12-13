package com.foodshare.organisation;

import com.foodshare.auth.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/organisations")
public class OrganisationController {
    private final OrganisationService organisationService;

    public OrganisationController(OrganisationService organisationService) {
        this.organisationService = organisationService;
    }

    @PostMapping("/register")
    public ResponseEntity<OrganisationDtos.OrganisationProfileDto> register(
            @Valid @RequestBody OrganisationDtos.RegisterOrganisationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(organisationService.register(req));
    }

    @GetMapping("/dashboard")
    public ResponseEntity<OrganisationDtos.OrganisationDashboardDto> dashboard(
            @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(organisationService.getDashboard(user.getUserId()));
    }

    @GetMapping("/nearby-donations")
    public ResponseEntity<List<OrganisationDtos.NearbySurplusDto>> nearbyDonations(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) Double maxDistanceKm,
            @RequestParam(required = false) String category) {
        return ResponseEntity.ok(organisationService.getNearbyDonations(user.getUserId(), maxDistanceKm, category));
    }

    @GetMapping("/donations")
    public ResponseEntity<List<OrganisationDtos.DonationItemDto>> donations(
            @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(organisationService.getDonations(user.getUserId()));
    }

    @PostMapping("/donations/{surplusId}/accept")
    public ResponseEntity<OrganisationDtos.DonationItemDto> accept(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long surplusId,
            @Valid @RequestBody OrganisationDtos.AcceptDonationRequest req) {
        return ResponseEntity.ok(organisationService.acceptDonation(user.getUserId(), user.getEmail(), surplusId, req));
    }

    @PostMapping("/donations/{surplusId}/reject")
    public ResponseEntity<OrganisationDtos.DonationItemDto> reject(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long surplusId,
            @Valid @RequestBody OrganisationDtos.RejectDonationRequest req) {
        return ResponseEntity.ok(organisationService.rejectDonation(user.getUserId(), user.getEmail(), surplusId, req));
    }

    @PostMapping("/donations/{requestId}/confirm-receipt")
    public ResponseEntity<OrganisationDtos.DonationItemDto> confirmReceipt(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long requestId,
            @Valid @RequestBody OrganisationDtos.ConfirmReceiptRequest req) {
        return ResponseEntity.ok(organisationService.confirmReceipt(user.getUserId(), user.getEmail(), requestId, req));
    }
}
