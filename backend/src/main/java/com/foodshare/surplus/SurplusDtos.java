package com.foodshare.surplus;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public final class SurplusDtos {
    public record CreateSurplusRequest(
            Long consumptionId,
            @NotBlank String foodName,
            @NotBlank String foodCategory,
            @Min(1) int totalPortions,
            @NotBlank String quantityDescription,
            @NotNull Instant preparedAt,
            @NotBlank String storageConditions,
            @NotBlank String packagingDetails,
            @NotBlank String collectionLocation,
            @NotNull Instant pickupDeadline,
            @NotBlank String dietaryInfo,
            @NotBlank String responsibleStaff,
            boolean safetyVerified,
            String safetyNotes,
            String imageUrl
    ) {}

    public record SurplusView(
            Long id,
            Long collegeId,
            Long canteenId,
            String canteenName,
            String collegeName,
            String foodName,
            String foodCategory,
            int totalPortions,
            int availablePortions,
            String quantityDescription,
            Instant preparedAt,
            String storageConditions,
            String packagingDetails,
            String collectionLocation,
            Instant pickupDeadline,
            String dietaryInfo,
            String responsibleStaff,
            boolean safetyVerified,
            String safetyNotes,
            String imageUrl,
            String status,
            Instant createdAt
    ) {}
}
