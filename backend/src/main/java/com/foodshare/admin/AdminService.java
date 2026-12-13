package com.foodshare.admin;

import com.foodshare.audit.AuditLog;
import com.foodshare.audit.AuditService;
import com.foodshare.canteen.Canteen;
import com.foodshare.canteen.CanteenAssignment;
import com.foodshare.canteen.CanteenAssignmentRepository;
import com.foodshare.canteen.CanteenRepository;
import com.foodshare.college.College;
import com.foodshare.college.CollegeRepository;
import com.foodshare.common.BusinessException;
import com.foodshare.common.PagedResponse;
import com.foodshare.hostel.Hostel;
import com.foodshare.hostel.HostelRepository;
import com.foodshare.hostel.HostelRoom;
import com.foodshare.hostel.HostelRoomRepository;
import com.foodshare.menu.MealSchedule;
import com.foodshare.menu.MealScheduleRepository;
import com.foodshare.menu.MealType;
import com.foodshare.menu.MealTypeRepository;
import com.foodshare.notification.NotificationService;
import com.foodshare.organisation.Organisation;
import com.foodshare.organisation.OrganisationDtos;
import com.foodshare.organisation.OrganisationRepository;
import com.foodshare.organisation.OrganisationService;
import com.foodshare.student.StudentProfile;
import com.foodshare.student.StudentProfileRepository;
import com.foodshare.user.Role;
import com.foodshare.user.RoleRepository;
import com.foodshare.user.User;
import com.foodshare.user.UserRepository;
import com.foodshare.warden.WardenAssignment;
import com.foodshare.warden.WardenAssignmentRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AdminService {
    private final CollegeRepository collegeRepository;
    private final HostelRepository hostelRepository;
    private final HostelRoomRepository roomRepository;
    private final CanteenRepository canteenRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final StudentProfileRepository studentRepository;
    private final WardenAssignmentRepository wardenAssignmentRepository;
    private final CanteenAssignmentRepository canteenAssignmentRepository;
    private final OrganisationRepository organisationRepository;
    private final MealTypeRepository mealTypeRepository;
    private final MealScheduleRepository scheduleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public AdminService(CollegeRepository collegeRepository,
                        HostelRepository hostelRepository,
                        HostelRoomRepository roomRepository,
                        CanteenRepository canteenRepository,
                        UserRepository userRepository,
                        RoleRepository roleRepository,
                        StudentProfileRepository studentRepository,
                        WardenAssignmentRepository wardenAssignmentRepository,
                        CanteenAssignmentRepository canteenAssignmentRepository,
                        OrganisationRepository organisationRepository,
                        MealTypeRepository mealTypeRepository,
                        MealScheduleRepository scheduleRepository,
                        PasswordEncoder passwordEncoder,
                        AuditService auditService,
                        NotificationService notificationService) {
        this.collegeRepository = collegeRepository;
        this.hostelRepository = hostelRepository;
        this.roomRepository = roomRepository;
        this.canteenRepository = canteenRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.studentRepository = studentRepository;
        this.wardenAssignmentRepository = wardenAssignmentRepository;
        this.canteenAssignmentRepository = canteenAssignmentRepository;
        this.organisationRepository = organisationRepository;
        this.mealTypeRepository = mealTypeRepository;
        this.scheduleRepository = scheduleRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public AdminDtos.AdminDashboardDto getDashboard(Long collegeId) {
        long colleges = collegeRepository.count();
        long hostels = collegeId != null ? hostelRepository.findByCollegeId(collegeId).size() : hostelRepository.count();
        long students = collegeId != null ? studentRepository.countByCollegeIdAndActiveTrue(collegeId) : studentRepository.count();
        long canteens = collegeId != null ? canteenRepository.findByCollegeIdAndActiveTrue(collegeId).size() : canteenRepository.count();
        long verifiedOrgs = organisationRepository.findByVerificationStatus("VERIFIED").size();
        long pendingOrgs = organisationRepository.findByVerificationStatus("PENDING").size();
        return new AdminDtos.AdminDashboardDto(colleges, hostels, students, canteens, verifiedOrgs, pendingOrgs);
    }

    @Transactional(readOnly = true)
    public List<College> listColleges() {
        return collegeRepository.findAll();
    }

    @Transactional
    public College createCollege(Long actorId, String actorEmail, AdminDtos.CreateCollegeRequest req) {
        if (collegeRepository.existsByCodeIgnoreCase(req.code().trim())) {
            throw new BusinessException("College code already exists", HttpStatus.CONFLICT);
        }
        College c = new College();
        c.setCode(req.code().trim().toUpperCase());
        c.setName(req.name().trim());
        c.setAddress(req.address());
        c.setCity(req.city());
        c.setState(req.state());
        c.setLatitude(req.latitude());
        c.setLongitude(req.longitude());
        c.setContactEmail(req.contactEmail());
        c.setContactPhone(req.contactPhone());
        College saved = collegeRepository.save(c);
        auditService.record(saved.getId(), actorId, actorEmail, "CREATE_COLLEGE", "COLLEGE",
                String.valueOf(saved.getId()), saved.getCode());
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Hostel> listHostels(Long collegeId) {
        return collegeId != null ? hostelRepository.findByCollegeId(collegeId) : hostelRepository.findAll();
    }

    @Transactional
    public Hostel createHostel(Long actorId, String actorEmail, Long actorCollegeId, AdminDtos.CreateHostelRequest req) {
        Long cid = req.collegeId() != null ? req.collegeId() : actorCollegeId;
        if (cid == null) throw new BusinessException("College ID is required", HttpStatus.BAD_REQUEST);
        if (hostelRepository.findByCollegeIdAndCodeIgnoreCase(cid, req.code().trim()).isPresent()) {
            throw new BusinessException("Hostel code already exists in this college", HttpStatus.CONFLICT);
        }
        Hostel h = new Hostel();
        h.setCollegeId(cid);
        h.setCode(req.code().trim().toUpperCase());
        h.setName(req.name().trim());
        h.setGenderType(req.genderType() != null ? req.genderType().trim().toUpperCase() : "COED");
        h.setTotalCapacity(req.totalCapacity());
        h.setAddress(req.address());
        Hostel saved = hostelRepository.save(h);
        auditService.record(cid, actorId, actorEmail, "CREATE_HOSTEL", "HOSTEL",
                String.valueOf(saved.getId()), saved.getCode());
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Canteen> listCanteens(Long collegeId) {
        return collegeId != null ? canteenRepository.findByCollegeIdAndActiveTrue(collegeId) : canteenRepository.findAll();
    }

    @Transactional
    public Canteen createCanteen(Long actorId, String actorEmail, Long actorCollegeId, AdminDtos.CreateCanteenRequest req) {
        Long cid = req.collegeId() != null ? req.collegeId() : actorCollegeId;
        if (cid == null) throw new BusinessException("College ID is required", HttpStatus.BAD_REQUEST);
        if (canteenRepository.findByCollegeIdAndCodeIgnoreCase(cid, req.code().trim()).isPresent()) {
            throw new BusinessException("Canteen code already exists in this college", HttpStatus.CONFLICT);
        }
        Canteen c = new Canteen();
        c.setCollegeId(cid);
        c.setCode(req.code().trim().toUpperCase());
        c.setName(req.name().trim());
        c.setLocation(req.location());
        c.setLatitude(req.latitude());
        c.setLongitude(req.longitude());
        c.setCapacityPerMeal(req.capacityPerMeal());
        if (req.defaultBufferPercent() != null) c.setDefaultBufferPercent(req.defaultBufferPercent());
        if (req.defaultNonResponderRate() != null) c.setDefaultNonResponderRate(req.defaultNonResponderRate());
        Canteen saved = canteenRepository.save(c);
        auditService.record(cid, actorId, actorEmail, "CREATE_CANTEEN", "CANTEEN",
                String.valueOf(saved.getId()), saved.getCode());
        return saved;
    }

    @Transactional(readOnly = true)
    public PagedResponse<AdminDtos.UserView> listUsers(Long collegeId, int page, int size) {
        Page<User> p = collegeId != null
                ? userRepository.findByCollegeId(collegeId, PageRequest.of(page, size))
                : userRepository.findAll(PageRequest.of(page, size));
        List<AdminDtos.UserView> items = p.getContent().stream().map(u -> new AdminDtos.UserView(
                u.getId(), u.getCollegeId(), u.getEmail(), u.getFullName(), u.getPhone(), u.isActive(),
                u.getRoles().stream().map(Role::getName).collect(Collectors.toSet()))).toList();
        return new PagedResponse<>(items, p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages(), p.isLast());
    }

    @Transactional
    public AdminDtos.UserView createUser(Long actorId, String actorEmail, Long actorCollegeId, AdminDtos.CreateUserRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.email().trim())) {
            throw new BusinessException("Email already registered", HttpStatus.CONFLICT);
        }
        Long cid = req.collegeId() != null ? req.collegeId() : actorCollegeId;
        String roleName = req.roleName().startsWith("ROLE_") ? req.roleName().toUpperCase() : "ROLE_" + req.roleName().toUpperCase();
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new BusinessException("Invalid role: " + req.roleName(), HttpStatus.BAD_REQUEST));

        User u = new User();
        u.setCollegeId(cid);
        u.setEmail(req.email().trim().toLowerCase());
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        u.setFullName(req.fullName().trim());
        u.setPhone(req.phone());
        u.setActive(true);
        u.getRoles().add(role);
        User saved = userRepository.save(u);

        if ("ROLE_STUDENT".equals(roleName)) {
            if (req.hostelId() == null || req.studentCode() == null || req.studentCode().isBlank()) {
                throw new BusinessException("hostelId and studentCode are required for students", HttpStatus.BAD_REQUEST);
            }
            StudentProfile sp = new StudentProfile();
            sp.setUserId(saved.getId());
            sp.setCollegeId(cid);
            sp.setHostelId(req.hostelId());
            sp.setStudentCode(req.studentCode().trim());
            sp.setDepartment(req.department());
            sp.setYearOfStudy(req.yearOfStudy() != null ? req.yearOfStudy() : 1);
            sp.setDietaryPreference(req.dietaryPreference() != null ? req.dietaryPreference() : "VEG");
            studentRepository.save(sp);
        } else if ("ROLE_WARDEN".equals(roleName)) {
            if (req.hostelId() == null) {
                throw new BusinessException("hostelId is required for wardens", HttpStatus.BAD_REQUEST);
            }
            WardenAssignment wa = new WardenAssignment();
            wa.setUserId(saved.getId());
            wa.setCollegeId(cid);
            wa.setHostelId(req.hostelId());
            wardenAssignmentRepository.save(wa);
        } else if ("ROLE_CANTEEN_MANAGER".equals(roleName)) {
            if (req.canteenId() == null) {
                throw new BusinessException("canteenId is required for canteen managers", HttpStatus.BAD_REQUEST);
            }
            CanteenAssignment ca = new CanteenAssignment();
            ca.setUserId(saved.getId());
            ca.setCollegeId(cid);
            ca.setCanteenId(req.canteenId());
            canteenAssignmentRepository.save(ca);
        }

        auditService.record(cid, actorId, actorEmail, "CREATE_USER", "USER",
                String.valueOf(saved.getId()), saved.getEmail() + " (" + roleName + ")");

        return new AdminDtos.UserView(saved.getId(), saved.getCollegeId(), saved.getEmail(),
                saved.getFullName(), saved.getPhone(), saved.isActive(), Set.of(roleName));
    }

    @Transactional
    public AdminDtos.CsvImportResult importStudentsCsv(Long actorId, String actorEmail, Long collegeId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("CSV file is empty", HttpStatus.BAD_REQUEST);
        }
        Role studentRole = roleRepository.findByName("ROLE_STUDENT")
                .orElseThrow(() -> new BusinessException("ROLE_STUDENT missing", HttpStatus.INTERNAL_SERVER_ERROR));

        int imported = 0;
        int skipped = 0;
        List<String> errors = new ArrayList<>();

        try (Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).setTrim(true).build().parse(reader)) {
            for (CSVRecord rec : parser) {
                try {
                    String email = rec.get("email").toLowerCase();
                    String fullName = rec.get("fullName");
                    String studentCode = rec.get("studentCode");
                    String hostelCode = rec.get("hostelCode");
                    String department = rec.isMapped("department") ? rec.get("department") : "General";
                    String roomNumber = rec.isMapped("roomNumber") ? rec.get("roomNumber") : "";
                    String dietary = rec.isMapped("dietaryPreference") && !rec.get("dietaryPreference").isBlank()
                            ? rec.get("dietaryPreference") : "VEG";

                    if (userRepository.existsByEmailIgnoreCase(email)
                            || studentRepository.existsByCollegeIdAndStudentCodeIgnoreCase(collegeId, studentCode)) {
                        skipped++;
                        continue;
                    }
                    Hostel hostel = hostelRepository.findByCollegeIdAndCodeIgnoreCase(collegeId, hostelCode)
                            .orElseThrow(() -> new BusinessException("Unknown hostelCode: " + hostelCode));

                    Long roomId = null;
                    if (!roomNumber.isBlank()) {
                        roomId = roomRepository.findByHostelIdAndRoomNumberIgnoreCase(hostel.getId(), roomNumber)
                                .orElseGet(() -> {
                                    HostelRoom r = new HostelRoom();
                                    r.setHostelId(hostel.getId());
                                    r.setRoomNumber(roomNumber);
                                    return roomRepository.save(r);
                                }).getId();
                    }

                    User u = new User();
                    u.setCollegeId(collegeId);
                    u.setEmail(email);
                    u.setPasswordHash(passwordEncoder.encode("Foodshare@123"));
                    u.setFullName(fullName);
                    u.getRoles().add(studentRole);
                    User savedUser = userRepository.save(u);

                    StudentProfile sp = new StudentProfile();
                    sp.setUserId(savedUser.getId());
                    sp.setCollegeId(collegeId);
                    sp.setHostelId(hostel.getId());
                    sp.setRoomId(roomId);
                    sp.setStudentCode(studentCode);
                    sp.setDepartment(department);
                    sp.setDietaryPreference(dietary.toUpperCase());
                    studentRepository.save(sp);
                    imported++;
                } catch (Exception ex) {
                    skipped++;
                    errors.add("Row " + rec.getRecordNumber() + ": " + ex.getMessage());
                }
            }
        } catch (Exception ex) {
            throw new BusinessException("Failed to parse CSV: " + ex.getMessage(), HttpStatus.BAD_REQUEST);
        }

        auditService.record(collegeId, actorId, actorEmail, "IMPORT_STUDENTS_CSV", "STUDENT",
                null, "imported=" + imported + ", skipped=" + skipped);
        return new AdminDtos.CsvImportResult(imported, skipped, errors);
    }

    @Transactional(readOnly = true)
    public List<OrganisationDtos.OrganisationProfileDto> listOrganisations() {
        return organisationRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(OrganisationService::toProfileDto)
                .toList();
    }

    @Transactional
    public OrganisationDtos.OrganisationProfileDto verifyOrganisation(
            Long actorId, String actorEmail, Long collegeId, AdminDtos.VerifyOrganisationRequest req) {
        Organisation org = organisationRepository.findById(req.organisationId())
                .orElseThrow(() -> new BusinessException("Organisation not found", HttpStatus.NOT_FOUND));
        if (!req.approve() && (req.reason() == null || req.reason().isBlank())) {
            throw new BusinessException("Reason is required when rejecting an organisation", HttpStatus.BAD_REQUEST);
        }
        org.setVerificationStatus(req.approve() ? "VERIFIED" : "REJECTED");
        org.setVerifiedBy(actorId);
        org.setVerifiedAt(Instant.now());
        org.setRejectionReason(req.approve() ? null : req.reason().trim());
        Organisation saved = organisationRepository.save(org);

        auditService.record(collegeId, actorId, actorEmail,
                req.approve() ? "VERIFY_ORGANISATION" : "REJECT_ORGANISATION",
                "ORGANISATION", String.valueOf(saved.getId()),
                saved.getName() + " -> " + saved.getVerificationStatus());

        notificationService.notifyUser(org.getUserId(), collegeId,
                "Organisation Verification " + (req.approve() ? "Approved" : "Rejected"),
                req.approve()
                        ? "Your organisation " + org.getName() + " is now verified and can accept food donations."
                        : "Your organisation verification was rejected: " + req.reason(),
                "ORG_VERIFICATION", "ORGANISATION", org.getId());

        return OrganisationService.toProfileDto(saved);
    }

    @Transactional(readOnly = true)
    public List<AdminDtos.MealScheduleView> listMealSchedules(Long collegeId) {
        Map<Long, MealType> mtMap = mealTypeRepository.findAll().stream()
                .collect(Collectors.toMap(MealType::getId, m -> m));
        return scheduleRepository.findByCollegeIdAndActiveTrue(collegeId).stream()
                .map(s -> {
                    MealType mt = mtMap.get(s.getMealTypeId());
                    return new AdminDtos.MealScheduleView(
                            s.getId(), s.getCollegeId(),
                            mt != null ? mt.getCode() : "", mt != null ? mt.getDisplayName() : "",
                            s.getStartTime(), s.getEndTime(),
                            s.getBookingCutoffMinutesBefore(), s.getSameDayCutoffTime());
                }).toList();
    }

    @Transactional
    public AdminDtos.MealScheduleView upsertMealSchedule(Long actorId, String actorEmail, Long actorCollegeId,
                                                         AdminDtos.MealScheduleRequest req) {
        Long cid = req.collegeId() != null ? req.collegeId() : actorCollegeId;
        MealType mt = mealTypeRepository.findByCodeIgnoreCase(req.mealTypeCode().trim())
                .orElseThrow(() -> new BusinessException("Invalid meal type", HttpStatus.BAD_REQUEST));

        MealSchedule s = scheduleRepository.findByCollegeIdAndMealTypeId(cid, mt.getId())
                .orElseGet(MealSchedule::new);
        s.setCollegeId(cid);
        s.setMealTypeId(mt.getId());
        s.setStartTime(req.startTime());
        s.setEndTime(req.endTime());
        s.setBookingCutoffMinutesBefore(req.bookingCutoffMinutesBefore());
        s.setSameDayCutoffTime(req.sameDayCutoffTime());
        s.setActive(true);
        MealSchedule saved = scheduleRepository.save(s);

        auditService.record(cid, actorId, actorEmail, "UPDATE_MEAL_SCHEDULE", "MEAL_SCHEDULE",
                String.valueOf(saved.getId()), mt.getCode() + " cutoff=" + req.sameDayCutoffTime());

        return new AdminDtos.MealScheduleView(saved.getId(), saved.getCollegeId(), mt.getCode(), mt.getDisplayName(),
                saved.getStartTime(), saved.getEndTime(), saved.getBookingCutoffMinutesBefore(), saved.getSameDayCutoffTime());
    }

    @Transactional(readOnly = true)
    public PagedResponse<AuditLog> getAuditLogs(Long collegeId, int page, int size) {
        Page<AuditLog> p = auditService.getLogs(collegeId, PageRequest.of(page, size));
        return new PagedResponse<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages(), p.isLast());
    }
}
