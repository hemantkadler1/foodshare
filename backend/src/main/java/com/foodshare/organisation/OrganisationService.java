package com.foodshare.organisation;

import com.foodshare.audit.AuditService;
import com.foodshare.canteen.Canteen;
import com.foodshare.canteen.CanteenRepository;
import com.foodshare.college.College;
import com.foodshare.college.CollegeRepository;
import com.foodshare.common.BusinessException;
import com.foodshare.donation.DonationHandover;
import com.foodshare.donation.DonationHandoverRepository;
import com.foodshare.donation.DonationRequest;
import com.foodshare.donation.DonationRequestRepository;
import com.foodshare.notification.NotificationService;
import com.foodshare.surplus.SurplusFood;
import com.foodshare.surplus.SurplusFoodRepository;
import com.foodshare.surplus.SurplusService;
import com.foodshare.user.Role;
import com.foodshare.user.RoleRepository;
import com.foodshare.user.User;
import com.foodshare.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class OrganisationService {
    private final OrganisationRepository organisationRepository;
    private final OrganisationRequirementRepository requirementRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final SurplusFoodRepository surplusRepository;
    private final CanteenRepository canteenRepository;
    private final CollegeRepository collegeRepository;
    private final DonationRequestRepository donationRequestRepository;
    private final DonationHandoverRepository handoverRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public OrganisationService(OrganisationRepository organisationRepository,
                               OrganisationRequirementRepository requirementRepository,
                               UserRepository userRepository,
                               RoleRepository roleRepository,
                               PasswordEncoder passwordEncoder,
                               SurplusFoodRepository surplusRepository,
                               CanteenRepository canteenRepository,
                               CollegeRepository collegeRepository,
                               DonationRequestRepository donationRequestRepository,
                               DonationHandoverRepository handoverRepository,
                               NotificationService notificationService,
                               AuditService auditService) {
        this.organisationRepository = organisationRepository;
        this.requirementRepository = requirementRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.surplusRepository = surplusRepository;
        this.canteenRepository = canteenRepository;
        this.collegeRepository = collegeRepository;
        this.donationRequestRepository = donationRequestRepository;
        this.handoverRepository = handoverRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional
    public OrganisationDtos.OrganisationProfileDto register(OrganisationDtos.RegisterOrganisationRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            throw new BusinessException("Email is already registered", HttpStatus.CONFLICT);
        }
        Role orgRole = roleRepository.findByName("ROLE_ORGANISATION")
                .orElseThrow(() -> new BusinessException("Organisation role not configured", HttpStatus.INTERNAL_SERVER_ERROR));

        User user = new User();
        user.setEmail(req.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setFullName(req.fullName().trim());
        user.setPhone(req.mobileNumber().trim());
        user.setActive(true);
        user.getRoles().add(orgRole);
        User savedUser = userRepository.save(user);

        Organisation org = new Organisation();
        org.setUserId(savedUser.getId());
        org.setName(req.organisationName().trim());
        org.setCategory(req.category().trim().toUpperCase());
        org.setContactPerson(req.contactPerson().trim());
        org.setMobileNumber(req.mobileNumber().trim());
        org.setEmail(savedUser.getEmail());
        org.setFullAddress(req.fullAddress().trim());
        org.setLatitude(req.latitude());
        org.setLongitude(req.longitude());
        org.setRegistrationNumber(req.registrationNumber().trim());
        org.setPeopleServed(req.peopleServed());
        org.setOperatingHours(req.operatingHours().trim());
        org.setVerificationStatus("PENDING");
        Organisation savedOrg = organisationRepository.save(org);

        OrganisationRequirement or = new OrganisationRequirement();
        or.setOrganisationId(savedOrg.getId());
        or.setPreferredFoodCategories(req.preferredFoodCategories());
        or.setDietaryRestrictions(req.dietaryRestrictions());
        or.setMaxDistanceKm(req.maxDistanceKm() != null ? req.maxDistanceKm() : new BigDecimal("25.00"));
        requirementRepository.save(or);

        auditService.record(null, savedUser.getId(), savedUser.getEmail(),
                "REGISTER_ORGANISATION", "ORGANISATION", String.valueOf(savedOrg.getId()),
                savedOrg.getName() + " (" + savedOrg.getCategory() + ")");

        return toProfileDto(savedOrg);
    }

    @Transactional(readOnly = true)
    public OrganisationDtos.OrganisationDashboardDto getDashboard(Long userId) {
        Organisation org = getOrgByUser(userId);
        List<OrganisationDtos.NearbySurplusDto> nearby = getNearbyDonations(userId, null, null);
        List<OrganisationDtos.DonationItemDto> donations = getDonations(userId);
        int accepted = (int) donations.stream().filter(d -> "ACCEPTED".equals(d.status())).count();
        int completed = (int) donations.stream().filter(d -> "COMPLETED".equals(d.status())).count();
        int totalPortions = donations.stream()
                .filter(d -> "COMPLETED".equals(d.status()))
                .mapToInt(OrganisationDtos.DonationItemDto::requestedPortions)
                .sum();

        return new OrganisationDtos.OrganisationDashboardDto(
                toProfileDto(org), nearby.size(), accepted, completed, totalPortions, nearby, donations);
    }

    @Transactional(readOnly = true)
    public List<OrganisationDtos.NearbySurplusDto> getNearbyDonations(Long userId, Double maxDistanceKm, String category) {
        Organisation org = getOrgByUser(userId);
        OrganisationRequirement req = requirementRepository.findByOrganisationId(org.getId()).orElse(null);
        double maxKm = maxDistanceKm != null ? maxDistanceKm
                : (req != null && req.getMaxDistanceKm() != null ? req.getMaxDistanceKm().doubleValue() : 25.0);

        List<SurplusFood> available = surplusRepository
                .findBySafetyVerifiedTrueAndAvailablePortionsGreaterThanAndPickupDeadlineAfterOrderByPickupDeadlineAsc(
                        0, Instant.now());

        Map<Long, Canteen> canteenMap = canteenRepository.findAll().stream()
                .collect(Collectors.toMap(Canteen::getId, c -> c));
        Map<Long, College> collegeMap = collegeRepository.findAll().stream()
                .collect(Collectors.toMap(College::getId, c -> c));

        List<OrganisationDtos.NearbySurplusDto> result = new ArrayList<>();
        for (SurplusFood sf : available) {
            if (category != null && !category.isBlank() && !sf.getFoodCategory().equalsIgnoreCase(category.trim())) {
                continue;
            }
            Canteen c = canteenMap.get(sf.getCanteenId());
            College col = collegeMap.get(sf.getCollegeId());
            double srcLat = c != null && c.getLatitude() != null ? c.getLatitude().doubleValue()
                    : (col != null && col.getLatitude() != null ? col.getLatitude().doubleValue() : 0.0);
            double srcLon = c != null && c.getLongitude() != null ? c.getLongitude().doubleValue()
                    : (col != null && col.getLongitude() != null ? col.getLongitude().doubleValue() : 0.0);
            double dist = Math.round(SurplusService.haversineKm(
                    srcLat, srcLon, org.getLatitude().doubleValue(), org.getLongitude().doubleValue()) * 10.0) / 10.0;

            if (srcLat == 0.0 || dist <= maxKm) {
                result.add(new OrganisationDtos.NearbySurplusDto(
                        sf.getId(), sf.getCollegeId(),
                        col != null ? col.getName() : "",
                        c != null ? c.getName() : "",
                        sf.getFoodName(), sf.getFoodCategory(),
                        sf.getTotalPortions(), sf.getAvailablePortions(),
                        sf.getQuantityDescription(), sf.getPreparedAt(), sf.getPickupDeadline(),
                        sf.getStorageConditions(), sf.getPackagingDetails(), sf.getCollectionLocation(),
                        sf.getDietaryInfo(), dist, sf.isSafetyVerified()
                ));
            }
        }
        result.sort(Comparator.comparingDouble(OrganisationDtos.NearbySurplusDto::distanceKm));
        return result;
    }

    @Transactional
    public OrganisationDtos.DonationItemDto acceptDonation(Long userId, String actorEmail, Long surplusId,
                                                           OrganisationDtos.AcceptDonationRequest req) {
        Organisation org = getOrgByUser(userId);
        if (!"VERIFIED".equals(org.getVerificationStatus())) {
            throw new BusinessException(
                    "Only verified organisations can accept donations. Current status: " + org.getVerificationStatus(),
                    HttpStatus.FORBIDDEN);
        }

        SurplusFood sf = surplusRepository.findById(surplusId)
                .orElseThrow(() -> new BusinessException("Surplus food listing not found", HttpStatus.NOT_FOUND));

        if (!sf.isSafetyVerified()) {
            throw new BusinessException("Surplus food is not safety verified", HttpStatus.BAD_REQUEST);
        }
        if (sf.getPickupDeadline().isBefore(Instant.now())) {
            throw new BusinessException("Pickup deadline has already expired", HttpStatus.BAD_REQUEST);
        }
        if (sf.getAvailablePortions() <= 0) {
            throw new BusinessException("No portions remaining for this surplus listing", HttpStatus.CONFLICT);
        }
        if (req.requestedPortions() > sf.getAvailablePortions()) {
            throw new BusinessException(
                    "Requested portions (" + req.requestedPortions() + ") exceed available portions ("
                            + sf.getAvailablePortions() + ")", HttpStatus.CONFLICT);
        }

        int remaining = sf.getAvailablePortions() - req.requestedPortions();
        sf.setAvailablePortions(remaining);
        sf.setStatus(remaining == 0 ? "ALLOCATED" : "PARTIALLY_ALLOCATED");
        surplusRepository.save(sf);

        DonationRequest dr = new DonationRequest();
        dr.setSurplusFoodId(sf.getId());
        dr.setOrganisationId(org.getId());
        dr.setCollegeId(sf.getCollegeId());
        dr.setRequestedPortions(req.requestedPortions());
        dr.setStatus("ACCEPTED");
        dr.setScheduledPickupTime(req.scheduledPickupTime() != null ? req.scheduledPickupTime() : Instant.now().plusSeconds(1800));
        dr.setNotes(req.notes());
        DonationRequest saved = donationRequestRepository.save(dr);

        auditService.record(sf.getCollegeId(), userId, actorEmail,
                "ACCEPT_DONATION", "DONATION_REQUEST", String.valueOf(saved.getId()),
                org.getName() + " accepted " + req.requestedPortions() + " portions of " + sf.getFoodName());

        return toDonationItem(saved, sf, null);
    }

    @Transactional
    public OrganisationDtos.DonationItemDto rejectDonation(Long userId, String actorEmail, Long surplusId,
                                                           OrganisationDtos.RejectDonationRequest req) {
        Organisation org = getOrgByUser(userId);
        SurplusFood sf = surplusRepository.findById(surplusId)
                .orElseThrow(() -> new BusinessException("Surplus food listing not found", HttpStatus.NOT_FOUND));

        DonationRequest dr = new DonationRequest();
        dr.setSurplusFoodId(sf.getId());
        dr.setOrganisationId(org.getId());
        dr.setCollegeId(sf.getCollegeId());
        dr.setRequestedPortions(0);
        dr.setStatus("REJECTED");
        dr.setRejectionReason(req.reason().trim());
        DonationRequest saved = donationRequestRepository.save(dr);

        auditService.record(sf.getCollegeId(), userId, actorEmail,
                "REJECT_DONATION", "DONATION_REQUEST", String.valueOf(saved.getId()), req.reason().trim());

        return toDonationItem(saved, sf, null);
    }

    @Transactional
    public OrganisationDtos.DonationItemDto confirmReceipt(Long userId, String actorEmail, Long requestId,
                                                           OrganisationDtos.ConfirmReceiptRequest req) {
        Organisation org = getOrgByUser(userId);
        DonationRequest dr = donationRequestRepository.findById(requestId)
                .orElseThrow(() -> new BusinessException("Donation request not found", HttpStatus.NOT_FOUND));
        if (!dr.getOrganisationId().equals(org.getId())) {
            throw new BusinessException("Forbidden", HttpStatus.FORBIDDEN);
        }
        if (!"ACCEPTED".equals(dr.getStatus())) {
            throw new BusinessException("Only accepted donations can be confirmed as received", HttpStatus.BAD_REQUEST);
        }

        DonationHandover handover = new DonationHandover();
        handover.setDonationRequestId(dr.getId());
        handover.setSurplusFoodId(dr.getSurplusFoodId());
        handover.setOrganisationId(org.getId());
        handover.setPortionsDelivered(req.portionsDelivered());
        handover.setHandedOverBy(req.handedOverBy().trim());
        handover.setReceivedBy(req.receivedBy().trim());
        handover.setConditionNotes(req.conditionNotes());
        handover.setConfirmedByOrg(true);
        DonationHandover savedHandover = handoverRepository.save(handover);

        dr.setStatus("COMPLETED");
        donationRequestRepository.save(dr);

        SurplusFood sf = surplusRepository.findById(dr.getSurplusFoodId()).orElse(null);
        if (sf != null && sf.getAvailablePortions() == 0) {
            boolean anyPending = donationRequestRepository.findBySurplusFoodIdOrderByCreatedAtDesc(sf.getId())
                    .stream().anyMatch(r -> "ACCEPTED".equals(r.getStatus()));
            if (!anyPending) {
                sf.setStatus("COMPLETED");
                surplusRepository.save(sf);
            }
        }

        auditService.record(dr.getCollegeId(), userId, actorEmail,
                "CONFIRM_DONATION_HANDOVER", "DONATION_HANDOVER", String.valueOf(savedHandover.getId()),
                "Delivered " + req.portionsDelivered() + " portions to " + org.getName());

        return toDonationItem(dr, sf, savedHandover);
    }

    @Transactional(readOnly = true)
    public List<OrganisationDtos.DonationItemDto> getDonations(Long userId) {
        Organisation org = getOrgByUser(userId);
        List<DonationRequest> list = donationRequestRepository.findByOrganisationIdOrderByCreatedAtDesc(org.getId());
        Map<Long, SurplusFood> sfMap = surplusRepository.findAllById(
                list.stream().map(DonationRequest::getSurplusFoodId).toList())
                .stream().collect(Collectors.toMap(SurplusFood::getId, s -> s));

        return list.stream().map(r -> {
            SurplusFood sf = sfMap.get(r.getSurplusFoodId());
            DonationHandover ho = handoverRepository.findByDonationRequestId(r.getId()).orElse(null);
            return toDonationItem(r, sf, ho);
        }).toList();
    }

    private Organisation getOrgByUser(Long userId) {
        return organisationRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException("Organisation profile not found", HttpStatus.NOT_FOUND));
    }

    private OrganisationDtos.DonationItemDto toDonationItem(DonationRequest r, SurplusFood sf, DonationHandover ho) {
        Canteen c = sf != null ? canteenRepository.findById(sf.getCanteenId()).orElse(null) : null;
        College col = collegeRepository.findById(r.getCollegeId()).orElse(null);
        return new OrganisationDtos.DonationItemDto(
                r.getId(), r.getSurplusFoodId(),
                sf != null ? sf.getFoodName() : "",
                col != null ? col.getName() : "",
                c != null ? c.getName() : "",
                sf != null ? sf.getCollectionLocation() : "",
                r.getRequestedPortions(), r.getStatus(),
                sf != null ? sf.getPickupDeadline() : null,
                r.getScheduledPickupTime(),
                ho != null ? ho.getHandoverTime() : null,
                ho != null ? ho.getReceivedBy() : null,
                r.getCreatedAt()
        );
    }

    public static OrganisationDtos.OrganisationProfileDto toProfileDto(Organisation o) {
        return new OrganisationDtos.OrganisationProfileDto(
                o.getId(), o.getName(), o.getCategory(), o.getContactPerson(),
                o.getMobileNumber(), o.getEmail(), o.getFullAddress(),
                o.getLatitude(), o.getLongitude(), o.getRegistrationNumber(),
                o.getPeopleServed(), o.getOperatingHours(), o.getVerificationStatus(),
                o.getRejectionReason(), o.getVerifiedAt()
        );
    }
}
