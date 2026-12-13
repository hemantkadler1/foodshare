package com.foodshare.warden;

import com.foodshare.auth.CustomUserDetails;
import com.foodshare.booking.BookingDtos;
import com.foodshare.common.PagedResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/warden")
public class WardenController {
    private final WardenService wardenService;

    public WardenController(WardenService wardenService) {
        this.wardenService = wardenService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<WardenDtos.WardenDashboardDto> dashboard(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) Long hostelId,
            @RequestParam(required = false) LocalDate date) {
        return ResponseEntity.ok(wardenService.getDashboard(user.getUserId(), hostelId, date));
    }

    @GetMapping("/meal-demand")
    public ResponseEntity<WardenDtos.WardenDashboardDto> mealDemand(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) Long hostelId,
            @RequestParam(required = false) LocalDate date) {
        return ResponseEntity.ok(wardenService.getDashboard(user.getUserId(), hostelId, date));
    }

    @GetMapping("/students")
    public ResponseEntity<PagedResponse<WardenDtos.WardenStudentRow>> students(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) Long hostelId,
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String roomNumber,
            @RequestParam(defaultValue = "false") boolean onlyPending,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(wardenService.getStudents(
                user.getUserId(), hostelId, date, search, department, roomNumber, onlyPending, page, size));
    }

    @PostMapping("/demand/submit")
    public ResponseEntity<WardenDtos.MealCountSummary> submitDemand(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody WardenDtos.SubmitDemandRequest req) {
        return ResponseEntity.ok(wardenService.submitDemandSummary(user.getUserId(), user.getEmail(), req));
    }

    @PostMapping("/reminders")
    public ResponseEntity<Map<String, Integer>> sendReminders(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody WardenDtos.ReminderRequest req) {
        return ResponseEntity.ok(wardenService.sendReminders(user.getUserId(), user.getEmail(), req));
    }

    @GetMapping("/booking-exceptions")
    public ResponseEntity<List<BookingDtos.ExceptionDto>> exceptions(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) Long hostelId) {
        return ResponseEntity.ok(wardenService.getExceptions(user.getUserId(), hostelId));
    }

    @PostMapping("/booking-exceptions/{id}/approve")
    public ResponseEntity<BookingDtos.ExceptionDto> approve(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id,
            @Valid @RequestBody WardenDtos.ExceptionDecisionRequest req) {
        return ResponseEntity.ok(wardenService.decideException(user.getUserId(), user.getEmail(), id, true, req.reason()));
    }

    @PostMapping("/booking-exceptions/{id}/reject")
    public ResponseEntity<BookingDtos.ExceptionDto> reject(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id,
            @Valid @RequestBody WardenDtos.ExceptionDecisionRequest req) {
        return ResponseEntity.ok(wardenService.decideException(user.getUserId(), user.getEmail(), id, false, req.reason()));
    }
}
