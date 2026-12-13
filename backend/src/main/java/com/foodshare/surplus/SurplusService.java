package com.foodshare.surplus;

import com.foodshare.audit.AuditService;
import com.foodshare.canteen.Canteen;
import com.foodshare.canteen.CanteenDtos;
import com.foodshare.canteen.CanteenRepository;
import com.foodshare.canteen.CanteenService;
import com.foodshare.college.College;
import com.foodshare.college.CollegeRepository;
import com.foodshare.common.BusinessException;
import com.foodshare.donation.DonationHandover;
import com.foodshare.donation.DonationHandoverRepository;
import com.foodshare.donation.DonationRequest;
import com.foodshare.donation.DonationRequestRepository;
import com.foodshare.notification.NotificationService;
import com.foodshare.organisation.Organisation;
import com.foodshare.organisation.OrganisationRepository;
import com.foodshare.organisation.OrganisationRequirement;
import com.foodshare.organisation.OrganisationRequirementRepository;
import com.foodshare.preparation.FoodConsumption;
import com.foodshare.preparation.FoodConsumptionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SurplusService {
    private final SurplusFoodRepository surplusRepository;
    private final CanteenService canteenService;
    private final CanteenRepository canteenRepository;
    private final CollegeRepository collegeRepository;
    private final FoodConsumptionRepository consumptionRepository;
    private final OrganisationRepository organisationRepository;
    private final OrganisationRequirementRepository requirementRepository;
    private final DonationRequestRepository donationRequestRepository;
    private final DonationHandoverRepository handoverRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public SurplusService(SurplusFoodRepository surplusRepository,
                          CanteenService canteenService,
                          CanteenRepository canteenRepository,
                          CollegeRepository collegeRepository,
                          FoodConsumptionRepository consumptionRepository,
                          OrganisationRepository organisationRepository,
                          OrganisationRequirementRepository requirementRepository,
                          DonationRequestRepository donationRequestRepository,
                          DonationHandoverRepository handoverRepository,
                          NotificationService notificationService,
                          AuditService auditService) {
        this.surplusRepository = surplusRepository;
        this.canteenService = canteenService;
        this.canteenRepository = canteenRepository;
        this.collegeRepository = collegeRepository;
        this.consumptionRepository = consumptionRepository;
        this.organisationRepository = organisationRepository;
        this.requirementRepository = requirementRepository;
        this.donationRequestRepository = donationRequestRepository;
        this.handoverRepository = handoverRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    public record CanteenDonationRow(
            Long requestId,
            Long surplusId,
            String foodName,
            String organisationName,
            String organisationCategory,
            int requestedPortions,
            String status,
            Instant scheduledPickupTime,
            Instant handoverTime,
            String receivedBy
    ) {}

    @Transactional
    public CanteenDtos.CanteenDashboardDto getDashboardWithSurplus(Long userId, java.time.LocalDate date) {
        Canteen canteen = canteenService.resolveAssignedCanteen(userId);
        long activeSurplus = surplusRepository.countByCanteenIdAndStatusIn(
                canteen.getId(), List.of("AVAILABLE", "PARTIALLY_ALLOCATED"));
        return canteenService.getDashboard(userId, date, activeSurplus);
    }

    @Transactional
    public SurplusDtos.SurplusView createSurplus(Long userId, String actorEmail, SurplusDtos.CreateSurplusRequest req) {
        Canteen canteen = canteenService.resolveAssignedCanteen(userId);

        if (!req.safetyVerified()) {
            throw new BusinessException(
                    "Food safety verification is mandatory. Unsafe or unverified food cannot be listed.",
                    HttpStatus.BAD_REQUEST);
        }
        if (req.pickupDeadline().isBefore(Instant.now())) {
            throw new BusinessException(
                    "Pickup deadline must be in the future. Expired food cannot be listed.",
                    HttpStatus.BAD_REQUEST);
        }
        if (req.preparedAt().isAfter(Instant.now().plusSeconds(60))) {
            throw new BusinessException("Preparation time cannot be in the future.", HttpStatus.BAD_REQUEST);
        }
        if (req.consumptionId() != null) {
            FoodConsumption fc = consumptionRepository.findById(req.consumptionId())
                    .orElseThrow(() -> new BusinessException("Consumption record not found", HttpStatus.NOT_FOUND));
            if (!fc.getCanteenId().equals(canteen.getId())) {
                throw new BusinessException("Forbidden consumption record", HttpStatus.FORBIDDEN);
            }
            if (req.totalPortions() > fc.getMealsRemaining()) {
                throw new BusinessException(
                        "Surplus portions (" + req.totalPortions() + ") cannot exceed recorded remaining meals ("
                                + fc.getMealsRemaining() + ")", HttpStatus.BAD_REQUEST);
            }
        }

        SurplusFood sf = new SurplusFood();
        sf.setCollegeId(canteen.getCollegeId());
        sf.setCanteenId(canteen.getId());
        sf.setConsumptionId(req.consumptionId());
        sf.setFoodName(req.foodName().trim());
        sf.setFoodCategory(req.foodCategory().trim().toUpperCase());
        sf.setTotalPortions(req.totalPortions());
        sf.setAvailablePortions(req.totalPortions());
        sf.setQuantityDescription(req.quantityDescription().trim());
        sf.setPreparedAt(req.preparedAt());
        sf.setStorageConditions(req.storageConditions().trim());
        sf.setPackagingDetails(req.packagingDetails().trim());
        sf.setCollectionLocation(req.collectionLocation().trim());
        sf.setPickupDeadline(req.pickupDeadline());
        sf.setDietaryInfo(req.dietaryInfo().trim().toUpperCase());
        sf.setResponsibleStaff(req.responsibleStaff().trim());
        sf.setSafetyVerified(true);
        sf.setSafetyNotes(req.safetyNotes());
        sf.setVerifiedBy(userId);
        sf.setVerifiedAt(Instant.now());
        sf.setImageUrl(req.imageUrl());
        sf.setStatus("AVAILABLE");

        SurplusFood saved = surplusRepository.save(sf);
        auditService.record(canteen.getCollegeId(), userId, actorEmail,
                "PUBLISH_SURPLUS", "SURPLUS_FOOD", String.valueOf(saved.getId()),
                saved.getFoodName() + " (" + saved.getTotalPortions() + " portions)");

        notifyMatchingOrganisations(saved, canteen);
        College college = collegeRepository.findById(canteen.getCollegeId()).orElse(null);
        return toView(saved, canteen, college);
    }

    @Transactional(readOnly = true)
    public List<SurplusDtos.SurplusView> listCanteenSurplus(Long userId) {
        Canteen canteen = canteenService.resolveAssignedCanteen(userId);
        College college = collegeRepository.findById(canteen.getCollegeId()).orElse(null);
        return surplusRepository.findByCanteenIdOrderByCreatedAtDesc(canteen.getId()).stream()
                .map(sf -> toView(sf, canteen, college))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CanteenDonationRow> listCanteenDonations(Long userId) {
        Canteen canteen = canteenService.resolveAssignedCanteen(userId);
        List<DonationRequest> requests = donationRequestRepository.findByCollegeIdOrderByCreatedAtDesc(canteen.getCollegeId());
        Map<Long, SurplusFood> sfMap = surplusRepository.findByCollegeIdOrderByCreatedAtDesc(canteen.getCollegeId())
                .stream().collect(Collectors.toMap(SurplusFood::getId, s -> s));
        Map<Long, Organisation> orgMap = organisationRepository.findAll().stream()
                .collect(Collectors.toMap(Organisation::getId, o -> o));

        return requests.stream().map(r -> {
            SurplusFood sf = sfMap.get(r.getSurplusFoodId());
            Organisation org = orgMap.get(r.getOrganisationId());
            DonationHandover handover = handoverRepository.findByDonationRequestId(r.getId()).orElse(null);
            return new CanteenDonationRow(
                    r.getId(), r.getSurplusFoodId(),
                    sf != null ? sf.getFoodName() : "",
                    org != null ? org.getName() : "",
                    org != null ? org.getCategory() : "",
                    r.getRequestedPortions(), r.getStatus(), r.getScheduledPickupTime(),
                    handover != null ? handover.getHandoverTime() : null,
                    handover != null ? handover.getReceivedBy() : null
            );
        }).toList();
    }

    private void notifyMatchingOrganisations(SurplusFood sf, Canteen canteen) {
        College college = collegeRepository.findById(canteen.getCollegeId()).orElse(null);
        double srcLat = canteen.getLatitude() != null ? canteen.getLatitude().doubleValue()
                : (college != null && college.getLatitude() != null ? college.getLatitude().doubleValue() : 0.0);
        double srcLon = canteen.getLongitude() != null ? canteen.getLongitude().doubleValue()
                : (college != null && college.getLongitude() != null ? college.getLongitude().doubleValue() : 0.0);

        List<Organisation> verifiedOrgs = organisationRepository.findByVerificationStatus("VERIFIED");
        for (Organisation org : verifiedOrgs) {
            OrganisationRequirement req = requirementRepository.findByOrganisationId(org.getId()).orElse(null);
            double maxKm = req != null && req.getMaxDistanceKm() != null ? req.getMaxDistanceKm().doubleValue() : 25.0;
            double dist = haversineKm(srcLat, srcLon, org.getLatitude().doubleValue(), org.getLongitude().doubleValue());
            if (srcLat == 0.0 || dist <= maxKm) {
                notificationService.notifyUser(org.getUserId(), sf.getCollegeId(),
                        "Nearby Surplus Food Available",
                        sf.getFoodName() + " (" + sf.getAvailablePortions() + " portions) at "
                                + canteen.getName() + " (" + String.format("%.1f", dist) + " km away).",
                        "SURPLUS_AVAILABLE", "SURPLUS_FOOD", sf.getId());
            }
        }
    }

    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        if (lat1 == 0.0 && lon1 == 0.0) return 0.0;
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    public static SurplusDtos.SurplusView toView(SurplusFood sf, Canteen canteen, College college) {
        return new SurplusDtos.SurplusView(
                sf.getId(), sf.getCollegeId(), sf.getCanteenId(),
                canteen != null ? canteen.getName() : "",
                college != null ? college.getName() : "",
                sf.getFoodName(), sf.getFoodCategory(),
                sf.getTotalPortions(), sf.getAvailablePortions(), sf.getQuantityDescription(),
                sf.getPreparedAt(), sf.getStorageConditions(), sf.getPackagingDetails(),
                sf.getCollectionLocation(), sf.getPickupDeadline(), sf.getDietaryInfo(),
                sf.getResponsibleStaff(), sf.isSafetyVerified(), sf.getSafetyNotes(),
                sf.getImageUrl(), sf.getStatus(), sf.getCreatedAt()
        );
    }
}
