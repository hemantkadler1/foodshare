package com.foodshare.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;

public final class BookingDtos {
    public record CreateBookingRequest(
            @NotNull LocalDate mealDate,
            @NotBlank String mealTypeCode,
            @NotBlank String status
    ) {}

    public record UpdateBookingRequest(
            @NotBlank String status
    ) {}

    public record BookingDto(
            Long id,
            LocalDate mealDate,
            String mealTypeCode,
            String mealTypeName,
            String status,
            boolean locked,
            Instant bookedAt,
            Instant updatedAt,
            String overrideReason
    ) {}

    public record ExceptionRequest(
            @NotNull LocalDate mealDate,
            @NotBlank String mealTypeCode,
            @NotBlank String requestedStatus,
            @NotBlank String reason
    ) {}

    public record ExceptionDto(
            Long id,
            Long studentId,
            String studentCode,
            String studentName,
            Long hostelId,
            LocalDate mealDate,
            String mealTypeCode,
            String requestedStatus,
            String studentReason,
            String approvalStatus,
            String reviewReason,
            Instant reviewedAt,
            Instant createdAt
    ) {}
}
