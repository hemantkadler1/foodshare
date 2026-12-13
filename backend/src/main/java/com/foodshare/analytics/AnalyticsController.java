package com.foodshare.analytics;

import com.foodshare.auth.CustomUserDetails;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {
    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/canteen")
    @PreAuthorize("hasRole('CANTEEN_MANAGER')")
    public ResponseEntity<AnalyticsService.SystemAnalyticsDto> canteenAnalytics(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(defaultValue = "7") int days) {
        return ResponseEntity.ok(analyticsService.getCanteenAnalytics(user.getUserId(), days));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<AnalyticsService.SystemAnalyticsDto> adminAnalytics(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) Long collegeId,
            @RequestParam(defaultValue = "7") int days) {
        Long cid = collegeId != null ? collegeId : user.getCollegeId();
        return ResponseEntity.ok(analyticsService.getCollegeAnalytics(cid, days));
    }

    @GetMapping("/warden")
    @PreAuthorize("hasRole('WARDEN')")
    public ResponseEntity<Map<String, Object>> wardenAnalytics(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) Long hostelId) {
        return ResponseEntity.ok(analyticsService.getWardenAnalytics(user.getUserId(), hostelId));
    }

    @GetMapping("/organisation")
    @PreAuthorize("hasRole('ORGANISATION')")
    public ResponseEntity<Map<String, Object>> organisationAnalytics(
            @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(analyticsService.getOrganisationAnalytics(user.getUserId()));
    }

    @GetMapping("/surplus-weekly")
    @PreAuthorize("hasAnyRole('CANTEEN_MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<AnalyticsService.WeeklySurplusReportDto> weeklySurplusReport(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) Long collegeId,
            @RequestParam(defaultValue = "7") int days) {
        boolean isCanteenManager = user.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CANTEEN_MANAGER".equals(a.getAuthority()));
        if (isCanteenManager) {
            return ResponseEntity.ok(analyticsService.getCanteenWeeklySurplusReport(user.getUserId(), days));
        }
        Long cid = collegeId != null ? collegeId : user.getCollegeId();
        return ResponseEntity.ok(analyticsService.getWeeklySurplusReport(cid, days));
    }
}
