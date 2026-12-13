package com.foodshare.student;

import com.foodshare.booking.BookingDtos;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class StudentDtos {
    public record StudentProfileDto(
            Long id,
            String studentCode,
            String fullName,
            String email,
            String phone,
            String collegeName,
            String hostelName,
            String roomNumber,
            String department,
            Integer yearOfStudy,
            String dietaryPreference,
            String allergies
    ) {}

    public record MealSlotDto(
            LocalDate mealDate,
            String mealTypeCode,
            String mealTypeName,
            LocalTime startTime,
            LocalTime endTime,
            LocalTime cutoffTime,
            boolean locked,
            Long bookingId,
            String bookingStatus, // HAVING, NOT_HAVING, or PENDING
            String menuTitle,
            List<MenuItemView> menuItems
    ) {}

    public record MenuItemView(
            Long id,
            String itemName,
            String category,
            String dietaryInfo,
            String allergens,
            Integer calories,
            boolean available
    ) {}

    public record StudentDashboardDto(
            StudentProfileDto profile,
            LocalDate today,
            List<MealSlotDto> todayMeals,
            int pendingSelectionsCount,
            long unreadNotificationsCount,
            List<BookingDtos.BookingDto> upcomingBookings
    ) {}

    public record UpdateDietaryRequest(
            String dietaryPreference,
            String allergies
    ) {}
}
