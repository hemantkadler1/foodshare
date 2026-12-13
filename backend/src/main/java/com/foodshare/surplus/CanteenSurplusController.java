package com.foodshare.surplus;

import com.foodshare.auth.CustomUserDetails;
import com.foodshare.canteen.CanteenDtos;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/canteen")
public class CanteenSurplusController {
    private final SurplusService surplusService;

    public CanteenSurplusController(SurplusService surplusService) {
        this.surplusService = surplusService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<CanteenDtos.CanteenDashboardDto> dashboard(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) LocalDate date) {
        return ResponseEntity.ok(surplusService.getDashboardWithSurplus(user.getUserId(), date));
    }

    @GetMapping("/surplus")
    public ResponseEntity<List<SurplusDtos.SurplusView>> listSurplus(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(surplusService.listCanteenSurplus(user.getUserId()));
    }

    @PostMapping("/surplus")
    public ResponseEntity<SurplusDtos.SurplusView> createSurplus(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody SurplusDtos.CreateSurplusRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(surplusService.createSurplus(user.getUserId(), user.getEmail(), req));
    }

    @GetMapping("/donations")
    public ResponseEntity<List<SurplusService.CanteenDonationRow>> listDonations(
            @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(surplusService.listCanteenDonations(user.getUserId()));
    }
}
