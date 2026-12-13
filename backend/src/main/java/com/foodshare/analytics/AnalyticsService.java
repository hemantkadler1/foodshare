package com.foodshare.analytics;

import com.foodshare.booking.MealBooking;
import com.foodshare.booking.MealBookingRepository;
import com.foodshare.canteen.Canteen;
import com.foodshare.canteen.CanteenService;
import com.foodshare.common.TimeProvider;
import com.foodshare.donation.DonationRequest;
import com.foodshare.donation.DonationRequestRepository;
import com.foodshare.hostel.Hostel;
import com.foodshare.hostel.HostelRepository;
import com.foodshare.organisation.Organisation;
import com.foodshare.organisation.OrganisationRepository;
import com.foodshare.preparation.FoodConsumption;
import com.foodshare.preparation.FoodConsumptionRepository;
import com.foodshare.preparation.FoodPreparation;
import com.foodshare.preparation.FoodPreparationRepository;
import com.foodshare.student.StudentProfileRepository;
import com.foodshare.surplus.SurplusFood;
import com.foodshare.surplus.SurplusFoodRepository;
import com.foodshare.warden.WardenService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
public class AnalyticsService {
    private final MealBookingRepository bookingRepository;
    private final FoodPreparationRepository preparationRepository;
    private final FoodConsumptionRepository consumptionRepository;
    private final SurplusFoodRepository surplusRepository;
    private final DonationRequestRepository donationRequestRepository;
    private final HostelRepository hostelRepository;
    private final StudentProfileRepository studentRepository;
    private final OrganisationRepository organisationRepository;
    private final CanteenService canteenService;
    private final WardenService wardenService;
    private final TimeProvider timeProvider;

    public AnalyticsService(MealBookingRepository bookingRepository,
                            FoodPreparationRepository preparationRepository,
                            FoodConsumptionRepository consumptionRepository,
                            SurplusFoodRepository surplusRepository,
                            DonationRequestRepository donationRequestRepository,
                            HostelRepository hostelRepository,
                            StudentProfileRepository studentRepository,
                            OrganisationRepository organisationRepository,
                            CanteenService canteenService,
                            WardenService wardenService,
                            TimeProvider timeProvider) {
        this.bookingRepository = bookingRepository;
        this.preparationRepository = preparationRepository;
        this.consumptionRepository = consumptionRepository;
        this.surplusRepository = surplusRepository;
        this.donationRequestRepository = donationRequestRepository;
        this.hostelRepository = hostelRepository;
        this.studentRepository = studentRepository;
        this.organisationRepository = organisationRepository;
        this.canteenService = canteenService;
        this.wardenService = wardenService;
        this.timeProvider = timeProvider;
    }

    public record DailyTrendPoint(
            LocalDate date, int plannedQty, int actualPreparedQty, int mealsServed, int mealsRemaining
    ) {}

    public record HostelComparisonPoint(
            String hostelName, int totalStudents, int todayHaving, int todayNotHaving, int todayNoResponse
    ) {}

    public record SystemAnalyticsDto(
            long totalBookings,
            int totalPlannedQty,
            int totalActualPrepared,
            int totalMealsServed,
            int totalSurplusRecorded,
            int totalPortionsDonated,
            int unallocatedSurplus,
            List<DailyTrendPoint> dailyTrend,
            List<HostelComparisonPoint> hostelComparison
    ) {}

    @Transactional(readOnly = true)
    public SystemAnalyticsDto getCollegeAnalytics(Long collegeId, int days) {
        LocalDate end = timeProvider.today();
        LocalDate start = end.minusDays(Math.max(1, days - 1));

        List<FoodPreparation> preps = preparationRepository.findByCollegeIdAndMealDateBetween(collegeId, start, end);
        List<FoodConsumption> cons = consumptionRepository.findByCollegeIdAndMealDateBetween(collegeId, start, end);
        List<SurplusFood> surpluses = surplusRepository.findByCollegeIdOrderByCreatedAtDesc(collegeId);
        List<DonationRequest> donations = donationRequestRepository.findByCollegeIdOrderByCreatedAtDesc(collegeId);

        int totalPlanned = preps.stream().mapToInt(FoodPreparation::getPlannedQty).sum();
        int totalActual = preps.stream().mapToInt(FoodPreparation::getActualPreparedQty).sum();
        int totalServed = cons.stream().mapToInt(FoodConsumption::getMealsServed).sum();
        int totalSurplus = cons.stream().mapToInt(FoodConsumption::getMealsRemaining).sum();
        int totalDonated = donations.stream()
                .filter(d -> "COMPLETED".equals(d.getStatus()) || "ACCEPTED".equals(d.getStatus()))
                .mapToInt(DonationRequest::getRequestedPortions).sum();
        int unallocated = surpluses.stream().mapToInt(SurplusFood::getAvailablePortions).sum();

        List<DailyTrendPoint> trend = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            LocalDate cur = d;
            int dp = preps.stream().filter(p -> p.getMealDate().equals(cur)).mapToInt(FoodPreparation::getPlannedQty).sum();
            int da = preps.stream().filter(p -> p.getMealDate().equals(cur)).mapToInt(FoodPreparation::getActualPreparedQty).sum();
            int ds = cons.stream().filter(c -> c.getMealDate().equals(cur)).mapToInt(FoodConsumption::getMealsServed).sum();
            int dr = cons.stream().filter(c -> c.getMealDate().equals(cur)).mapToInt(FoodConsumption::getMealsRemaining).sum();
            trend.add(new DailyTrendPoint(cur, dp, da, ds, dr));
        }

        List<Hostel> hostels = hostelRepository.findByCollegeIdAndActiveTrue(collegeId);
        List<MealBooking> todayBookings = bookingRepository.findByCollegeIdAndMealDate(collegeId, end);
        List<HostelComparisonPoint> hostelComp = hostels.stream().map(h -> {
            int total = (int) studentRepository.countByHostelIdAndActiveTrue(h.getId());
            List<MealBooking> hb = todayBookings.stream().filter(b -> b.getHostelId().equals(h.getId())).toList();
            int having = (int) hb.stream().filter(b -> "HAVING".equals(b.getStatus())).count();
            int notHaving = (int) hb.stream().filter(b -> "NOT_HAVING".equals(b.getStatus())).count();
            int noResp = Math.max(0, total * 3 - having - notHaving);
            return new HostelComparisonPoint(h.getName(), total, having, notHaving, noResp);
        }).toList();

        return new SystemAnalyticsDto(
                todayBookings.size(), totalPlanned, totalActual, totalServed,
                totalSurplus, totalDonated, unallocated, trend, hostelComp);
    }

    @Transactional(readOnly = true)
    public SystemAnalyticsDto getCanteenAnalytics(Long userId, int days) {
        Canteen canteen = canteenService.resolveAssignedCanteen(userId);
        return getCollegeAnalytics(canteen.getCollegeId(), days);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getWardenAnalytics(Long userId, Long hostelId) {
        Hostel hostel = wardenService.resolveAssignedHostel(userId, hostelId);
        LocalDate today = timeProvider.today();
        int totalStudents = (int) studentRepository.countByHostelIdAndActiveTrue(hostel.getId());
        List<Map<String, Object>> daily = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            List<MealBooking> bookings = bookingRepository.findByHostelIdAndMealDate(hostel.getId(), d);
            long having = bookings.stream().filter(b -> "HAVING".equals(b.getStatus())).count();
            long notHaving = bookings.stream().filter(b -> "NOT_HAVING".equals(b.getStatus())).count();
            daily.add(Map.of("date", d.toString(), "having", having, "notHaving", notHaving));
        }
        return Map.of("hostelName", hostel.getName(), "totalStudents", totalStudents, "dailyParticipation", daily);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getOrganisationAnalytics(Long userId) {
        Organisation org = organisationRepository.findByUserId(userId).orElseThrow();
        List<DonationRequest> requests = donationRequestRepository.findByOrganisationIdOrderByCreatedAtDesc(org.getId());
        long completed = requests.stream().filter(r -> "COMPLETED".equals(r.getStatus())).count();
        long accepted = requests.stream().filter(r -> "ACCEPTED".equals(r.getStatus())).count();
        int portionsReceived = requests.stream()
                .filter(r -> "COMPLETED".equals(r.getStatus()))
                .mapToInt(DonationRequest::getRequestedPortions).sum();
        return Map.of(
                "organisationName", org.getName(),
                "totalRequests", requests.size(),
                "completedCollections", completed,
                "activeAccepted", accepted,
                "totalPortionsReceived", portionsReceived
        );
    }

    public record DailySurplusPoint(
            LocalDate date,
            int recordedSurplus,
            int publishedPortions,
            int donatedPortions,
            int availablePortions
    ) {}

    public record CategorySurplusPoint(
            String category,
            int batches,
            int totalPortions,
            int donatedPortions,
            int availablePortions
    ) {}

    public record SurplusBatchItem(
            Long id,
            LocalDate date,
            String foodName,
            String foodCategory,
            int totalPortions,
            int availablePortions,
            int donatedPortions,
            String status,
            boolean safetyVerified,
            String responsibleStaff
    ) {}

    public record WeeklySurplusReportDto(
            LocalDate startDate,
            LocalDate endDate,
            int totalSurplusPortions,
            int donatedPortions,
            int availablePortions,
            int expiredPortions,
            int batchCount,
            double redistributionRatePct,
            List<DailySurplusPoint> dailyBreakdown,
            List<CategorySurplusPoint> categoryBreakdown,
            List<SurplusBatchItem> batches
    ) {}

    @Transactional(readOnly = true)
    public WeeklySurplusReportDto getCanteenWeeklySurplusReport(Long userId, int days) {
        Canteen canteen = canteenService.resolveAssignedCanteen(userId);
        return getWeeklySurplusReport(canteen.getCollegeId(), days);
    }

    @Transactional(readOnly = true)
    public WeeklySurplusReportDto getWeeklySurplusReport(Long collegeId, int days) {
        int windowDays = Math.max(1, Math.min(days, 90));
        LocalDate end = timeProvider.today();
        LocalDate start = end.minusDays(windowDays - 1L);

        List<FoodConsumption> cons = consumptionRepository.findByCollegeIdAndMealDateBetween(collegeId, start, end);
        List<SurplusFood> windowSurpluses = surplusRepository.findByCollegeIdOrderByCreatedAtDesc(collegeId).stream()
                .filter(s -> {
                    LocalDate d = s.getCreatedAt().atZone(TimeProvider.IST_ZONE).toLocalDate();
                    return !d.isBefore(start) && !d.isAfter(end);
                })
                .toList();

        int totalSurplusPortions = windowSurpluses.stream().mapToInt(SurplusFood::getTotalPortions).sum();
        int donatedPortions = windowSurpluses.stream()
                .mapToInt(s -> Math.max(0, s.getTotalPortions() - s.getAvailablePortions()))
                .sum();
        int availablePortions = windowSurpluses.stream()
                .filter(s -> "AVAILABLE".equals(s.getStatus()) || "PARTIALLY_ALLOCATED".equals(s.getStatus()))
                .mapToInt(SurplusFood::getAvailablePortions)
                .sum();
        int expiredPortions = windowSurpluses.stream()
                .filter(s -> "EXPIRED".equals(s.getStatus()) || "REJECTED_SAFETY".equals(s.getStatus()))
                .mapToInt(SurplusFood::getAvailablePortions)
                .sum();
        double redistributionRatePct = totalSurplusPortions > 0
                ? Math.round((donatedPortions * 1000.0) / totalSurplusPortions) / 10.0
                : 0.0;

        List<DailySurplusPoint> dailyBreakdown = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            LocalDate cur = d;
            int recorded = cons.stream()
                    .filter(c -> c.getMealDate().equals(cur))
                    .mapToInt(FoodConsumption::getMealsRemaining)
                    .sum();
            List<SurplusFood> dayBatches = windowSurpluses.stream()
                    .filter(s -> s.getCreatedAt().atZone(TimeProvider.IST_ZONE).toLocalDate().equals(cur))
                    .toList();
            int published = dayBatches.stream().mapToInt(SurplusFood::getTotalPortions).sum();
            int donated = dayBatches.stream()
                    .mapToInt(s -> Math.max(0, s.getTotalPortions() - s.getAvailablePortions()))
                    .sum();
            int avail = dayBatches.stream().mapToInt(SurplusFood::getAvailablePortions).sum();
            dailyBreakdown.add(new DailySurplusPoint(cur, recorded, published, donated, avail));
        }

        Map<String, List<SurplusFood>> byCat = new LinkedHashMap<>();
        for (SurplusFood s : windowSurpluses) {
            byCat.computeIfAbsent(s.getFoodCategory(), k -> new ArrayList<>()).add(s);
        }
        List<CategorySurplusPoint> categoryBreakdown = byCat.entrySet().stream()
                .map(e -> {
                    int tot = e.getValue().stream().mapToInt(SurplusFood::getTotalPortions).sum();
                    int don = e.getValue().stream()
                            .mapToInt(s -> Math.max(0, s.getTotalPortions() - s.getAvailablePortions()))
                            .sum();
                    int av = e.getValue().stream().mapToInt(SurplusFood::getAvailablePortions).sum();
                    return new CategorySurplusPoint(e.getKey(), e.getValue().size(), tot, don, av);
                })
                .toList();

        List<SurplusBatchItem> batches = windowSurpluses.stream()
                .map(s -> new SurplusBatchItem(
                        s.getId(),
                        s.getCreatedAt().atZone(TimeProvider.IST_ZONE).toLocalDate(),
                        s.getFoodName(),
                        s.getFoodCategory(),
                        s.getTotalPortions(),
                        s.getAvailablePortions(),
                        Math.max(0, s.getTotalPortions() - s.getAvailablePortions()),
                        s.getStatus(),
                        s.isSafetyVerified(),
                        s.getResponsibleStaff()))
                .toList();

        return new WeeklySurplusReportDto(
                start, end, totalSurplusPortions, donatedPortions, availablePortions,
                expiredPortions, windowSurpluses.size(), redistributionRatePct,
                dailyBreakdown, categoryBreakdown, batches);
    }
}
