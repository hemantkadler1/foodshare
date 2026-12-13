package com.foodshare.admin;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

public final class AdminDtos {
    public record AdminDashboardDto(
            long collegesCount,
            long hostelsCount,
            long studentsCount,
            long canteensCount,
            long verifiedOrgsCount,
            long pendingOrgsCount
    ) {}

    public record CreateCollegeRequest(
            @NotBlank String code,
            @NotBlank String name,
            String address,
            String city,
            String state,
            BigDecimal latitude,
            BigDecimal longitude,
            String contactEmail,
            String contactPhone
    ) {}

    public record CreateHostelRequest(
            Long collegeId,
            @NotBlank String code,
            @NotBlank String name,
            String genderType,
            @Min(1) int totalCapacity,
            String address
    ) {}

    public record CreateCanteenRequest(
            Long collegeId,
            @NotBlank String code,
            @NotBlank String name,
            String location,
            BigDecimal latitude,
            BigDecimal longitude,
            @Min(1) int capacityPerMeal,
            BigDecimal defaultBufferPercent,
            BigDecimal defaultNonResponderRate
    ) {}

    public record CreateUserRequest(
            Long collegeId,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8) String password,
            @NotBlank String fullName,
            String phone,
            @NotBlank String roleName,
            Long hostelId,
            Long canteenId,
            String studentCode,
            String department,
            Integer yearOfStudy,
            String dietaryPreference
    ) {}

    public record UserView(
            Long id, Long collegeId, String email, String fullName,
            String phone, boolean active, Set<String> roles
    ) {}

    public record VerifyOrganisationRequest(
            @NotNull Long organisationId,
            boolean approve,
            String reason
    ) {}

    public record MealScheduleRequest(
            Long collegeId,
            @NotBlank String mealTypeCode,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            @Min(0) int bookingCutoffMinutesBefore,
            @NotNull LocalTime sameDayCutoffTime
    ) {}

    public record MealScheduleView(
            Long id, Long collegeId, String mealTypeCode, String mealTypeName,
            LocalTime startTime, LocalTime endTime,
            int bookingCutoffMinutesBefore, LocalTime sameDayCutoffTime
    ) {}

    public record CsvImportResult(
            int importedCount,
            int skippedCount,
            List<String> errors
    ) {}
}
