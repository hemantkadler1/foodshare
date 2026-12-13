package com.foodshare.student;

import com.foodshare.auth.CustomUserDetails;
import com.foodshare.booking.BookingDtos;
import com.foodshare.booking.BookingService;
import com.foodshare.common.PagedResponse;
import com.foodshare.common.TimeProvider;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/student")
public class StudentController {
    private final StudentService studentService;
    private final BookingService bookingService;
    private final TimeProvider timeProvider;

    public StudentController(StudentService studentService,
                             BookingService bookingService,
                             TimeProvider timeProvider) {
        this.studentService = studentService;
        this.bookingService = bookingService;
        this.timeProvider = timeProvider;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<StudentDtos.StudentDashboardDto> dashboard(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(studentService.getDashboard(user.getUserId()));
    }

    @GetMapping("/meals")
    public ResponseEntity<List<StudentDtos.MealSlotDto>> meals(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate) {
        LocalDate start = startDate != null ? startDate : timeProvider.today();
        LocalDate end = endDate != null ? endDate : start.plusDays(6);
        return ResponseEntity.ok(studentService.getMealSlots(user.getUserId(), start, end));
    }

    @PostMapping("/bookings")
    public ResponseEntity<BookingDtos.BookingDto> createBooking(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody BookingDtos.CreateBookingRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookingService.createBooking(user.getUserId(), user.getEmail(), req));
    }

    @PutMapping("/bookings/{id}")
    public ResponseEntity<BookingDtos.BookingDto> updateBooking(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id,
            @Valid @RequestBody BookingDtos.UpdateBookingRequest req) {
        return ResponseEntity.ok(bookingService.updateBooking(user.getUserId(), user.getEmail(), id, req));
    }

    @GetMapping("/bookings")
    public ResponseEntity<PagedResponse<BookingDtos.BookingDto>> history(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(bookingService.getBookingHistory(user.getUserId(), page, size));
    }

    @PostMapping("/exceptions")
    public ResponseEntity<BookingDtos.ExceptionDto> submitException(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody BookingDtos.ExceptionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookingService.submitException(user.getUserId(), user.getEmail(), req));
    }

    @GetMapping("/exceptions")
    public ResponseEntity<List<BookingDtos.ExceptionDto>> myExceptions(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(bookingService.getStudentExceptions(user.getUserId()));
    }

    @GetMapping("/profile")
    public ResponseEntity<StudentDtos.StudentProfileDto> profile(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(studentService.getProfile(user.getUserId()));
    }

    @PutMapping("/profile")
    public ResponseEntity<StudentDtos.StudentProfileDto> updateProfile(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestBody StudentDtos.UpdateDietaryRequest req) {
        return ResponseEntity.ok(studentService.updateDietary(user.getUserId(), req));
    }
}
