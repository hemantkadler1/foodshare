package com.foodshare.canteen;

import com.foodshare.demand.DemandEngineService;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class CanteenDtos {
    public record CanteenDashboardDto(
            Long canteenId,
            String canteenName,
            LocalDate date,
            int totalConfirmedBookings,
            int totalEstimatedDemand,
            int totalSuggestedPrep,
            int totalActualPrepared,
            int totalMealsServed,
            int totalRemainingFood,
            long activeSurplusListings,
            List<DemandEngineService.DemandEstimateDto> mealDemands
    ) {}

    public record HostelDemandRow(
            Long hostelId,
            String hostelName,
            String mealTypeCode,
            int totalStudents,
            int havingCount,
            int notHavingCount,
            int noResponseCount,
            String summaryStatus,
            Instant submittedAt
    ) {}

    public record EstimateRequest(
            @NotNull LocalDate mealDate,
            @NotBlank String mealTypeCode,
            BigDecimal bufferPercent,
            BigDecimal nonResponderRate
    ) {}

    public record OverridePredictionRequest(
            @NotNull @Min(0) Integer overriddenQty,
            @NotBlank String reason
    ) {}

    public record MenuItemInput(
            @NotBlank String itemName,
            String category,
            String dietaryInfo,
            String allergens,
            Integer calories,
            boolean available
    ) {}

    public record SaveMenuRequest(
            @NotNull LocalDate menuDate,
            @NotBlank String mealTypeCode,
            String title,
            String notes,
            boolean published,
            List<MenuItemInput> items
    ) {}

    public record MenuView(
            Long id,
            LocalDate menuDate,
            String mealTypeCode,
            String mealTypeName,
            String title,
            String notes,
            boolean published,
            List<MenuItemView> items
    ) {}

    public record MenuItemView(
            Long id, String itemName, String category, String dietaryInfo,
            String allergens, Integer calories, boolean available
    ) {}

    public record RecordPreparationRequest(
            @NotNull LocalDate mealDate,
            @NotBlank String mealTypeCode,
            @NotBlank String mealName,
            String menuSummary,
            @Min(1) int plannedQty,
            @Min(0) int actualPreparedQty,
            @NotBlank String kitchenLocation,
            @NotBlank String responsibleStaff
    ) {}

    public record PreparationView(
            Long id, LocalDate mealDate, String mealTypeCode, String mealName,
            String menuSummary, int plannedQty, int actualPreparedQty,
            Instant preparedAt, String kitchenLocation, String responsibleStaff
    ) {}

    public record RecordConsumptionRequest(
            @NotNull Long preparationId,
            @Min(0) int mealsServed,
            String notes
    ) {}

    public record ConsumptionView(
            Long id, Long preparationId, LocalDate mealDate, String mealTypeCode,
            int actualPreparedQty, int mealsServed, int mealsRemaining,
            String notes, Instant recordedAt
    ) {}

    public record InventoryItemRequest(
            Long id,
            @NotBlank String itemName,
            @NotBlank String category,
            @NotNull BigDecimal quantity,
            @NotBlank String unit,
            @NotNull BigDecimal reorderLevel
    ) {}

    public record UpdateSettingsRequest(
            @NotNull BigDecimal defaultBufferPercent,
            @NotNull BigDecimal defaultNonResponderRate
    ) {}
}
