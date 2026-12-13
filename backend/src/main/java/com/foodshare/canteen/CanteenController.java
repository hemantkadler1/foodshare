package com.foodshare.canteen;

import com.foodshare.auth.CustomUserDetails;
import com.foodshare.common.TimeProvider;
import com.foodshare.demand.DemandEngineService;
import com.foodshare.inventory.FoodInventory;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/canteen")
public class CanteenController {
    private final CanteenService canteenService;
    private final TimeProvider timeProvider;

    public CanteenController(CanteenService canteenService, TimeProvider timeProvider) {
        this.canteenService = canteenService;
        this.timeProvider = timeProvider;
    }

    @GetMapping("/demand")
    public ResponseEntity<List<CanteenDtos.HostelDemandRow>> demand(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) String mealTypeCode) {
        return ResponseEntity.ok(canteenService.getHostelWiseDemand(user.getUserId(), date, mealTypeCode));
    }

    @PostMapping("/demand/estimate")
    public ResponseEntity<DemandEngineService.DemandEstimateDto> estimate(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody CanteenDtos.EstimateRequest req) {
        return ResponseEntity.ok(canteenService.estimateDemand(user.getUserId(), req));
    }

    @PostMapping("/demand/{predictionId}/override")
    public ResponseEntity<DemandEngineService.DemandEstimateDto> override(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long predictionId,
            @Valid @RequestBody CanteenDtos.OverridePredictionRequest req) {
        return ResponseEntity.ok(canteenService.overridePrediction(
                user.getUserId(), user.getEmail(), predictionId, req));
    }

    @GetMapping("/menus")
    public ResponseEntity<List<CanteenDtos.MenuView>> menus(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate) {
        LocalDate start = startDate != null ? startDate : timeProvider.today();
        LocalDate end = endDate != null ? endDate : start.plusDays(6);
        return ResponseEntity.ok(canteenService.getMenus(user.getUserId(), start, end));
    }

    @PostMapping("/menus")
    public ResponseEntity<CanteenDtos.MenuView> saveMenu(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody CanteenDtos.SaveMenuRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(canteenService.saveMenu(user.getUserId(), user.getEmail(), req));
    }

    @GetMapping("/preparation")
    public ResponseEntity<List<CanteenDtos.PreparationView>> listPreparations(
            @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(canteenService.listPreparations(user.getUserId()));
    }

    @PostMapping("/preparation")
    public ResponseEntity<CanteenDtos.PreparationView> recordPreparation(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody CanteenDtos.RecordPreparationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(canteenService.recordPreparation(user.getUserId(), user.getEmail(), req));
    }

    @GetMapping("/consumption")
    public ResponseEntity<List<CanteenDtos.ConsumptionView>> listConsumptions(
            @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(canteenService.listConsumptions(user.getUserId()));
    }

    @PostMapping("/consumption")
    public ResponseEntity<CanteenDtos.ConsumptionView> recordConsumption(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody CanteenDtos.RecordConsumptionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(canteenService.recordConsumption(user.getUserId(), user.getEmail(), req));
    }

    @GetMapping("/inventory")
    public ResponseEntity<List<FoodInventory>> listInventory(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(canteenService.listInventory(user.getUserId()));
    }

    @PostMapping("/inventory")
    public ResponseEntity<FoodInventory> upsertInventory(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody CanteenDtos.InventoryItemRequest req) {
        return ResponseEntity.ok(canteenService.upsertInventory(user.getUserId(), req));
    }

    @PutMapping("/settings")
    public ResponseEntity<Canteen> updateSettings(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody CanteenDtos.UpdateSettingsRequest req) {
        return ResponseEntity.ok(canteenService.updateSettings(user.getUserId(), user.getEmail(), req));
    }
}
