package com.foodshare.organisation;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class OrganisationDtos {
    public record RegisterOrganisationRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8) String password,
            @NotBlank String fullName,
            @NotBlank String organisationName,
            @NotBlank String category,
            @NotBlank String contactPerson,
            @NotBlank String mobileNumber,
            @NotBlank String fullAddress,
            @NotNull BigDecimal latitude,
            @NotNull BigDecimal longitude,
            @NotBlank String registrationNumber,
            @Min(1) int peopleServed,
            @NotBlank String operatingHours,
            String preferredFoodCategories,
            String dietaryRestrictions,
            BigDecimal maxDistanceKm
    ) {}

    public record OrganisationProfileDto(
            Long id, String name, String category, String contactPerson,
            String mobileNumber, String email, String fullAddress,
            BigDecimal latitude, BigDecimal longitude, String registrationNumber,
            int peopleServed, String operatingHours, String verificationStatus,
            String rejectionReason, Instant verifiedAt
    ) {}

    public record NearbySurplusDto(
            Long surplusId, Long collegeId, String collegeName, String canteenName,
            String foodName, String foodCategory, int totalPortions, int availablePortions,
            String quantityDescription, Instant preparedAt, Instant pickupDeadline,
            String storageConditions, String packagingDetails, String collectionLocation,
            String dietaryInfo, double distanceKm, boolean safetyVerified
    ) {}

    public record AcceptDonationRequest(
            @Min(1) int requestedPortions,
            Instant scheduledPickupTime,
            String notes
    ) {}

    public record RejectDonationRequest(
            @NotBlank String reason
    ) {}

    public record ConfirmReceiptRequest(
            @Min(1) int portionsDelivered,
            @NotBlank String handedOverBy,
            @NotBlank String receivedBy,
            String conditionNotes
    ) {}

    public record DonationItemDto(
            Long requestId, Long surplusId, String foodName, String collegeName,
            String canteenName, String collectionLocation, int requestedPortions,
            String status, Instant pickupDeadline, Instant scheduledPickupTime,
            Instant handoverTime, String receivedBy, Instant createdAt
    ) {}

    public record OrganisationDashboardDto(
            OrganisationProfileDto profile,
            int nearbyDonationsCount,
            int acceptedCount,
            int completedCount,
            int totalPortionsReceived,
            List<NearbySurplusDto> nearbyDonations,
            List<DonationItemDto> recentDonations
    ) {}
}
