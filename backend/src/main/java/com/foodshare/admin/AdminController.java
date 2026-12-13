package com.foodshare.admin;

import com.foodshare.audit.AuditLog;
import com.foodshare.auth.CustomUserDetails;
import com.foodshare.canteen.Canteen;
import com.foodshare.college.College;
import com.foodshare.common.PagedResponse;
import com.foodshare.hostel.Hostel;
import com.foodshare.organisation.OrganisationDtos;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<AdminDtos.AdminDashboardDto> dashboard(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(adminService.getDashboard(user.getCollegeId()));
    }

    @GetMapping("/colleges")
    public ResponseEntity<List<College>> listColleges() {
        return ResponseEntity.ok(adminService.listColleges());
    }

    @PostMapping("/colleges")
    public ResponseEntity<College> createCollege(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody AdminDtos.CreateCollegeRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createCollege(user.getUserId(), user.getEmail(), req));
    }

    @GetMapping("/hostels")
    public ResponseEntity<List<Hostel>> listHostels(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(adminService.listHostels(user.getCollegeId()));
    }

    @PostMapping("/hostels")
    public ResponseEntity<Hostel> createHostel(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody AdminDtos.CreateHostelRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createHostel(user.getUserId(), user.getEmail(), user.getCollegeId(), req));
    }

    @GetMapping("/canteens")
    public ResponseEntity<List<Canteen>> listCanteens(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(adminService.listCanteens(user.getCollegeId()));
    }

    @PostMapping("/canteens")
    public ResponseEntity<Canteen> createCanteen(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody AdminDtos.CreateCanteenRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createCanteen(user.getUserId(), user.getEmail(), user.getCollegeId(), req));
    }

    @GetMapping("/users")
    public ResponseEntity<PagedResponse<AdminDtos.UserView>> listUsers(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.listUsers(user.getCollegeId(), page, size));
    }

    @PostMapping("/users")
    public ResponseEntity<AdminDtos.UserView> createUser(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody AdminDtos.CreateUserRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createUser(user.getUserId(), user.getEmail(), user.getCollegeId(), req));
    }

    @PostMapping(value = "/students/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AdminDtos.CsvImportResult> importStudents(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(adminService.importStudentsCsv(
                user.getUserId(), user.getEmail(), user.getCollegeId(), file));
    }

    @GetMapping("/organisations")
    public ResponseEntity<List<OrganisationDtos.OrganisationProfileDto>> listOrganisations() {
        return ResponseEntity.ok(adminService.listOrganisations());
    }

    @PostMapping("/organisations/verify")
    public ResponseEntity<OrganisationDtos.OrganisationProfileDto> verifyOrganisation(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody AdminDtos.VerifyOrganisationRequest req) {
        return ResponseEntity.ok(adminService.verifyOrganisation(
                user.getUserId(), user.getEmail(), user.getCollegeId(), req));
    }

    @GetMapping("/meal-schedules")
    public ResponseEntity<List<AdminDtos.MealScheduleView>> listSchedules(
            @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(adminService.listMealSchedules(user.getCollegeId()));
    }

    @PutMapping("/meal-schedules")
    public ResponseEntity<AdminDtos.MealScheduleView> upsertSchedule(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody AdminDtos.MealScheduleRequest req) {
        return ResponseEntity.ok(adminService.upsertMealSchedule(
                user.getUserId(), user.getEmail(), user.getCollegeId(), req));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<PagedResponse<AuditLog>> auditLogs(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        return ResponseEntity.ok(adminService.getAuditLogs(user.getCollegeId(), page, size));
    }
}
