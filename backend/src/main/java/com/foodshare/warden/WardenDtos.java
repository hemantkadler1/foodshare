package com.foodshare.warden;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class WardenDtos {
    public record MealCountSummary(
            String mealTypeCode,
            String mealTypeName,
            int totalStudents,
            int havingCount,
            int notHavingCount,
            int noResponseCount,
            double completionPercent,
            String summaryStatus,
            Instant submittedAt
    ) {}

    public record WardenDashboardDto(
            Long hostelId,
            String hostelName,
            LocalDate date,
            int totalStudents,
            double overallCompletionPercent,
            long pendingExceptionsCount,
            List<MealCountSummary> mealSummaries
    ) {}

    public record WardenStudentRow(
            Long studentId,
            String studentCode,
            String fullName,
            String email,
            String roomNumber,
            String department,
            Integer yearOfStudy,
            String breakfastStatus,
            String lunchStatus,
            String dinnerStatus
    ) {}

    public record SubmitDemandRequest(
            Long hostelId,
            @NotNull LocalDate mealDate,
            @NotBlank String mealTypeCode,
            String notes
    ) {}

    public record ExceptionDecisionRequest(
            @NotBlank String reason
    ) {}

    public record ReminderRequest(
            Long hostelId,
            @NotNull LocalDate mealDate,
            @NotBlank String mealTypeCode
    ) {}
}
