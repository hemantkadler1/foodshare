package com.foodshare.warden;

import com.foodshare.audit.AuditService;
import com.foodshare.booking.*;
import com.foodshare.common.BusinessException;
import com.foodshare.common.PagedResponse;
import com.foodshare.common.TimeProvider;
import com.foodshare.hostel.Hostel;
import com.foodshare.hostel.HostelRepository;
import com.foodshare.hostel.HostelRoom;
import com.foodshare.hostel.HostelRoomRepository;
import com.foodshare.menu.MealType;
import com.foodshare.menu.MealTypeRepository;
import com.foodshare.notification.NotificationService;
import com.foodshare.student.StudentProfile;
import com.foodshare.student.StudentProfileRepository;
import com.foodshare.user.User;
import com.foodshare.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class WardenService {
    private final WardenAssignmentRepository assignmentRepository;
    private final HostelRepository hostelRepository;
    private final HostelRoomRepository roomRepository;
    private final StudentProfileRepository studentRepository;
    private final UserRepository userRepository;
    private final MealTypeRepository mealTypeRepository;
    private final MealBookingRepository bookingRepository;
    private final BookingExceptionRepository exceptionRepository;
    private final HostelMealSummaryRepository summaryRepository;
    private final BookingService bookingService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final TimeProvider timeProvider;

    public WardenService(WardenAssignmentRepository assignmentRepository,
                         HostelRepository hostelRepository,
                         HostelRoomRepository roomRepository,
                         StudentProfileRepository studentRepository,
                         UserRepository userRepository,
                         MealTypeRepository mealTypeRepository,
                         MealBookingRepository bookingRepository,
                         BookingExceptionRepository exceptionRepository,
                         HostelMealSummaryRepository summaryRepository,
                         BookingService bookingService,
                         NotificationService notificationService,
                         AuditService auditService,
                         TimeProvider timeProvider) {
        this.assignmentRepository = assignmentRepository;
        this.hostelRepository = hostelRepository;
        this.roomRepository = roomRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.mealTypeRepository = mealTypeRepository;
        this.bookingRepository = bookingRepository;
        this.exceptionRepository = exceptionRepository;
        this.summaryRepository = summaryRepository;
        this.bookingService = bookingService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.timeProvider = timeProvider;
    }

    @Transactional(readOnly = true)
    public WardenDtos.WardenDashboardDto getDashboard(Long wardenUserId, Long requestedHostelId, LocalDate date) {
        Hostel hostel = resolveAssignedHostel(wardenUserId, requestedHostelId);
        LocalDate targetDate = date != null ? date : timeProvider.today();
        int totalStudents = (int) studentRepository.countByHostelIdAndActiveTrue(hostel.getId());
        List<MealType> mealTypes = mealTypeRepository.findAllByOrderBySortOrderAsc();
        List<MealBooking> bookings = bookingRepository.findByHostelIdAndMealDate(hostel.getId(), targetDate);
        Map<Long, HostelMealSummary> summaries = summaryRepository
                .findByHostelIdAndMealDateOrderByMealTypeIdAsc(hostel.getId(), targetDate)
                .stream().collect(Collectors.toMap(HostelMealSummary::getMealTypeId, s -> s));

        List<WardenDtos.MealCountSummary> mealSummaries = new ArrayList<>();
        double sumCompletion = 0.0;
        for (MealType mt : mealTypes) {
            List<MealBooking> forMeal = bookings.stream()
                    .filter(b -> b.getMealTypeId().equals(mt.getId()))
                    .toList();
            int having = (int) forMeal.stream().filter(b -> "HAVING".equals(b.getStatus())).count();
            int notHaving = (int) forMeal.stream().filter(b -> "NOT_HAVING".equals(b.getStatus())).count();
            int noResponse = Math.max(0, totalStudents - (having + notHaving));
            double completion = totalStudents == 0 ? 0.0 : ((having + notHaving) * 100.0) / totalStudents;
            sumCompletion += completion;
            HostelMealSummary saved = summaries.get(mt.getId());
            mealSummaries.add(new WardenDtos.MealCountSummary(
                    mt.getCode(), mt.getDisplayName(), totalStudents, having, notHaving, noResponse,
                    Math.round(completion * 10.0) / 10.0,
                    saved != null ? saved.getStatus() : "DRAFT",
                    saved != null ? saved.getSubmittedAt() : null
            ));
        }
        double overall = mealTypes.isEmpty() ? 0.0 : Math.round((sumCompletion / mealTypes.size()) * 10.0) / 10.0;
        long pendingEx = exceptionRepository.findByHostelIdAndApprovalStatusOrderByCreatedAtDesc(
                hostel.getId(), "PENDING").size();

        return new WardenDtos.WardenDashboardDto(
                hostel.getId(), hostel.getName(), targetDate, totalStudents, overall, pendingEx, mealSummaries);
    }

    @Transactional(readOnly = true)
    public PagedResponse<WardenDtos.WardenStudentRow> getStudents(
            Long wardenUserId, Long requestedHostelId, LocalDate date,
            String search, String department, String roomNumber, boolean onlyPending,
            int page, int size) {
        Hostel hostel = resolveAssignedHostel(wardenUserId, requestedHostelId);
        LocalDate targetDate = date != null ? date : timeProvider.today();

        List<StudentProfile> students = studentRepository.findByHostelIdAndActiveTrue(hostel.getId());
        Map<Long, User> userMap = userRepository.findAllById(
                students.stream().map(StudentProfile::getUserId).toList())
                .stream().collect(Collectors.toMap(User::getId, u -> u));
        Map<Long, String> roomMap = roomRepository.findByHostelId(hostel.getId())
                .stream().collect(Collectors.toMap(HostelRoom::getId, HostelRoom::getRoomNumber));
        Map<String, Long> mealIdByCode = mealTypeRepository.findAll()
                .stream().collect(Collectors.toMap(MealType::getCode, MealType::getId));

        Map<String, String> bookingStatusMap = bookingRepository.findByHostelIdAndMealDate(hostel.getId(), targetDate)
                .stream().collect(Collectors.toMap(
                        b -> b.getStudentId() + "_" + b.getMealTypeId(),
                        MealBooking::getStatus,
                        (a, b) -> a));

        Long bId = mealIdByCode.get("BREAKFAST");
        Long lId = mealIdByCode.get("LUNCH");
        Long dId = mealIdByCode.get("DINNER");

        List<WardenDtos.WardenStudentRow> filtered = students.stream().map(sp -> {
            User u = userMap.get(sp.getUserId());
            String rNo = sp.getRoomId() != null ? roomMap.getOrDefault(sp.getRoomId(), "Unassigned") : "Unassigned";
            String bStat = bookingStatusMap.getOrDefault(sp.getId() + "_" + bId, "NO_RESPONSE");
            String lStat = bookingStatusMap.getOrDefault(sp.getId() + "_" + lId, "NO_RESPONSE");
            String dStat = bookingStatusMap.getOrDefault(sp.getId() + "_" + dId, "NO_RESPONSE");
            return new WardenDtos.WardenStudentRow(
                    sp.getId(), sp.getStudentCode(),
                    u != null ? u.getFullName() : "",
                    u != null ? u.getEmail() : "",
                    rNo, sp.getDepartment(), sp.getYearOfStudy(), bStat, lStat, dStat);
        }).filter(row -> {
            if (search != null && !search.isBlank()) {
                String q = search.trim().toLowerCase();
                if (!row.fullName().toLowerCase().contains(q) && !row.studentCode().toLowerCase().contains(q)) {
                    return false;
                }
            }
            if (department != null && !department.isBlank()) {
                if (row.department() == null || !row.department().equalsIgnoreCase(department.trim())) {
                    return false;
                }
            }
            if (roomNumber != null && !roomNumber.isBlank()) {
                if (!row.roomNumber().equalsIgnoreCase(roomNumber.trim())) {
                    return false;
                }
            }
            if (onlyPending) {
                return "NO_RESPONSE".equals(row.breakfastStatus())
                        || "NO_RESPONSE".equals(row.lunchStatus())
                        || "NO_RESPONSE".equals(row.dinnerStatus());
            }
            return true;
        }).toList();

        int from = Math.min(page * size, filtered.size());
        int to = Math.min(from + size, filtered.size());
        int totalPages = size == 0 ? 1 : (int) Math.ceil((double) filtered.size() / size);
        return new PagedResponse<>(filtered.subList(from, to), page, size, filtered.size(), totalPages, to >= filtered.size());
    }

    @Transactional
    public WardenDtos.MealCountSummary submitDemandSummary(Long wardenUserId, String actorEmail,
                                                           WardenDtos.SubmitDemandRequest req) {
        Hostel hostel = resolveAssignedHostel(wardenUserId, req.hostelId());
        MealType mt = mealTypeRepository.findByCodeIgnoreCase(req.mealTypeCode().trim())
                .orElseThrow(() -> new BusinessException("Invalid meal type", HttpStatus.BAD_REQUEST));

        int total = (int) studentRepository.countByHostelIdAndActiveTrue(hostel.getId());
        List<MealBooking> bookings = bookingRepository.findByHostelIdAndMealDateAndMealTypeId(
                hostel.getId(), req.mealDate(), mt.getId());
        int having = (int) bookings.stream().filter(b -> "HAVING".equals(b.getStatus())).count();
        int notHaving = (int) bookings.stream().filter(b -> "NOT_HAVING".equals(b.getStatus())).count();
        int noResponse = Math.max(0, total - (having + notHaving));

        HostelMealSummary summary = summaryRepository
                .findByHostelIdAndMealDateAndMealTypeId(hostel.getId(), req.mealDate(), mt.getId())
                .orElseGet(HostelMealSummary::new);
        summary.setCollegeId(hostel.getCollegeId());
        summary.setHostelId(hostel.getId());
        summary.setMealDate(req.mealDate());
        summary.setMealTypeId(mt.getId());
        summary.setTotalStudents(total);
        summary.setHavingCount(having);
        summary.setNotHavingCount(notHaving);
        summary.setNoResponseCount(noResponse);
        summary.setStatus("SUBMITTED");
        summary.setSubmittedBy(wardenUserId);
        summary.setSubmittedAt(Instant.now());
        summary.setNotes(req.notes());
        summaryRepository.save(summary);

        auditService.record(hostel.getCollegeId(), wardenUserId, actorEmail,
                "SUBMIT_HOSTEL_DEMAND", "HOSTEL_MEAL_SUMMARY", String.valueOf(summary.getId()),
                hostel.getCode() + " " + req.mealDate() + " " + mt.getCode()
                        + " HAVING=" + having + " NOT_HAVING=" + notHaving + " NO_RESP=" + noResponse);

        double completion = total == 0 ? 0.0 : Math.round(((having + notHaving) * 1000.0) / total) / 10.0;
        return new WardenDtos.MealCountSummary(
                mt.getCode(), mt.getDisplayName(), total, having, notHaving, noResponse,
                completion, summary.getStatus(), summary.getSubmittedAt());
    }

    @Transactional
    public Map<String, Integer> sendReminders(Long wardenUserId, String actorEmail, WardenDtos.ReminderRequest req) {
        Hostel hostel = resolveAssignedHostel(wardenUserId, req.hostelId());
        MealType mt = mealTypeRepository.findByCodeIgnoreCase(req.mealTypeCode().trim())
                .orElseThrow(() -> new BusinessException("Invalid meal type", HttpStatus.BAD_REQUEST));

        Set<Long> respondedStudentIds = bookingRepository
                .findByHostelIdAndMealDateAndMealTypeId(hostel.getId(), req.mealDate(), mt.getId())
                .stream().map(MealBooking::getStudentId).collect(Collectors.toSet());

        List<StudentProfile> nonResponders = studentRepository.findByHostelIdAndActiveTrue(hostel.getId())
                .stream().filter(s -> !respondedStudentIds.contains(s.getId())).toList();

        for (StudentProfile s : nonResponders) {
            notificationService.notifyUser(s.getUserId(), hostel.getCollegeId(),
                    "Meal Booking Reminder",
                    "Please submit your " + mt.getDisplayName() + " availability for " + req.mealDate()
                            + " before the cutoff deadline.",
                    "BOOKING_REMINDER", "HOSTEL", hostel.getId());
        }

        auditService.record(hostel.getCollegeId(), wardenUserId, actorEmail,
                "SEND_REMINDERS", "HOSTEL", String.valueOf(hostel.getId()),
                "Sent reminders to " + nonResponders.size() + " students for " + req.mealDate() + " " + mt.getCode());

        return Map.of("remindersSent", nonResponders.size());
    }

    @Transactional(readOnly = true)
    public List<BookingDtos.ExceptionDto> getExceptions(Long wardenUserId, Long requestedHostelId) {
        Hostel hostel = resolveAssignedHostel(wardenUserId, requestedHostelId);
        Map<Long, MealType> mealTypes = mealTypeRepository.findAll().stream()
                .collect(Collectors.toMap(MealType::getId, m -> m));
        List<BookingException> list = exceptionRepository.findByHostelIdOrderByCreatedAtDesc(hostel.getId());
        Map<Long, StudentProfile> studentMap = studentRepository.findAllById(
                list.stream().map(BookingException::getStudentId).toList())
                .stream().collect(Collectors.toMap(StudentProfile::getId, s -> s));
        Map<Long, User> userMap = userRepository.findAllById(
                studentMap.values().stream().map(StudentProfile::getUserId).toList())
                .stream().collect(Collectors.toMap(User::getId, u -> u));

        return list.stream().map(ex -> {
            StudentProfile sp = studentMap.get(ex.getStudentId());
            User u = sp != null ? userMap.get(sp.getUserId()) : null;
            MealType mt = mealTypes.get(ex.getMealTypeId());
            return new BookingDtos.ExceptionDto(
                    ex.getId(), ex.getStudentId(),
                    sp != null ? sp.getStudentCode() : "",
                    u != null ? u.getFullName() : "",
                    ex.getHostelId(), ex.getMealDate(),
                    mt != null ? mt.getCode() : "",
                    ex.getRequestedStatus(), ex.getStudentReason(),
                    ex.getApprovalStatus(), ex.getReviewReason(),
                    ex.getReviewedAt(), ex.getCreatedAt()
            );
        }).toList();
    }

    @Transactional
    public BookingDtos.ExceptionDto decideException(Long wardenUserId, String actorEmail, Long exceptionId,
                                                    boolean approve, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BusinessException("Mandatory reason is required for exception decisions", HttpStatus.BAD_REQUEST);
        }
        BookingException ex = exceptionRepository.findById(exceptionId)
                .orElseThrow(() -> new BusinessException("Exception request not found", HttpStatus.NOT_FOUND));
        // Enforce warden hostel isolation
        resolveAssignedHostel(wardenUserId, ex.getHostelId());

        if (!"PENDING".equals(ex.getApprovalStatus())) {
            throw new BusinessException("Exception request has already been reviewed", HttpStatus.CONFLICT);
        }

        ex.setApprovalStatus(approve ? "APPROVED" : "REJECTED");
        ex.setReviewedBy(wardenUserId);
        ex.setReviewReason(reason.trim());
        ex.setReviewedAt(Instant.now());
        exceptionRepository.save(ex);

        StudentProfile sp = studentRepository.findById(ex.getStudentId())
                .orElseThrow(() -> new BusinessException("Student not found", HttpStatus.NOT_FOUND));
        MealType mt = mealTypeRepository.findById(ex.getMealTypeId())
                .orElseThrow(() -> new BusinessException("Meal type not found", HttpStatus.NOT_FOUND));

        if (approve) {
            MealBooking booking = bookingRepository.findByStudentIdAndMealDateAndMealTypeId(
                    sp.getId(), ex.getMealDate(), ex.getMealTypeId())
                    .orElseGet(() -> {
                        MealBooking b = new MealBooking();
                        b.setCollegeId(ex.getCollegeId());
                        b.setHostelId(ex.getHostelId());
                        b.setStudentId(sp.getId());
                        b.setMealDate(ex.getMealDate());
                        b.setMealTypeId(ex.getMealTypeId());
                        return b;
                    });
            String prev = booking.getStatus();
            booking.setStatus(ex.getRequestedStatus());
            booking.setOverrideBy(wardenUserId);
            booking.setOverrideReason(reason.trim());
            booking.setLocked(true);
            MealBooking saved = bookingRepository.save(booking);
            bookingService.recordBookingAudit(saved.getId(), sp.getId(), wardenUserId,
                    prev, ex.getRequestedStatus(), "WARDEN_OVERRIDE", reason.trim());
        }

        auditService.record(ex.getCollegeId(), wardenUserId, actorEmail,
                approve ? "APPROVE_BOOKING_EXCEPTION" : "REJECT_BOOKING_EXCEPTION",
                "BOOKING_EXCEPTION", String.valueOf(ex.getId()), reason.trim());

        notificationService.notifyUser(sp.getUserId(), ex.getCollegeId(),
                "Booking Exception " + (approve ? "Approved" : "Rejected"),
                "Your request for " + mt.getDisplayName() + " on " + ex.getMealDate()
                        + " was " + (approve ? "approved" : "rejected") + ": " + reason.trim(),
                "BOOKING_EXCEPTION", "BOOKING_EXCEPTION", ex.getId());

        User u = userRepository.findById(sp.getUserId()).orElse(null);
        return new BookingDtos.ExceptionDto(
                ex.getId(), sp.getId(), sp.getStudentCode(),
                u != null ? u.getFullName() : "", ex.getHostelId(),
                ex.getMealDate(), mt.getCode(), ex.getRequestedStatus(),
                ex.getStudentReason(), ex.getApprovalStatus(),
                ex.getReviewReason(), ex.getReviewedAt(), ex.getCreatedAt()
        );
    }

    public Hostel resolveAssignedHostel(Long wardenUserId, Long requestedHostelId) {
        List<WardenAssignment> assignments = assignmentRepository.findByUserIdAndActiveTrue(wardenUserId);
        if (assignments.isEmpty()) {
            throw new BusinessException("No hostel assigned to this warden", HttpStatus.FORBIDDEN);
        }
        Long targetId = requestedHostelId != null ? requestedHostelId : assignments.get(0).getHostelId();
        boolean assigned = assignments.stream().anyMatch(a -> a.getHostelId().equals(targetId));
        if (!assigned) {
            throw new BusinessException("You do not have access to this hostel", HttpStatus.FORBIDDEN);
        }
        return hostelRepository.findById(targetId)
                .orElseThrow(() -> new BusinessException("Hostel not found", HttpStatus.NOT_FOUND));
    }
}
