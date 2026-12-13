package com.foodshare.booking;

import com.foodshare.audit.AuditService;
import com.foodshare.common.BusinessException;
import com.foodshare.common.PagedResponse;
import com.foodshare.common.TimeProvider;
import com.foodshare.menu.MealSchedule;
import com.foodshare.menu.MealScheduleRepository;
import com.foodshare.menu.MealType;
import com.foodshare.menu.MealTypeRepository;
import com.foodshare.notification.NotificationService;
import com.foodshare.student.StudentProfile;
import com.foodshare.student.StudentProfileRepository;
import com.foodshare.user.User;
import com.foodshare.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class BookingService {
    private final MealBookingRepository bookingRepository;
    private final MealBookingAuditRepository bookingAuditRepository;
    private final BookingExceptionRepository exceptionRepository;
    private final StudentProfileRepository studentRepository;
    private final MealTypeRepository mealTypeRepository;
    private final MealScheduleRepository scheduleRepository;
    private final UserRepository userRepository;
    private final TimeProvider timeProvider;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public BookingService(MealBookingRepository bookingRepository,
                          MealBookingAuditRepository bookingAuditRepository,
                          BookingExceptionRepository exceptionRepository,
                          StudentProfileRepository studentRepository,
                          MealTypeRepository mealTypeRepository,
                          MealScheduleRepository scheduleRepository,
                          UserRepository userRepository,
                          TimeProvider timeProvider,
                          AuditService auditService,
                          NotificationService notificationService) {
        this.bookingRepository = bookingRepository;
        this.bookingAuditRepository = bookingAuditRepository;
        this.exceptionRepository = exceptionRepository;
        this.studentRepository = studentRepository;
        this.mealTypeRepository = mealTypeRepository;
        this.scheduleRepository = scheduleRepository;
        this.userRepository = userRepository;
        this.timeProvider = timeProvider;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional
    public BookingDtos.BookingDto createBooking(Long userId, String actorEmail, BookingDtos.CreateBookingRequest req) {
        StudentProfile student = getStudentByUser(userId);
        String status = validateStatus(req.status());
        MealType mealType = getMealType(req.mealTypeCode());
        validateBookingWindowAndDeadline(student.getCollegeId(), req.mealDate(), mealType);

        if (bookingRepository.findByStudentIdAndMealDateAndMealTypeId(
                student.getId(), req.mealDate(), mealType.getId()).isPresent()) {
            throw new BusinessException(
                    "Booking already exists for this date and meal. Use update instead.", HttpStatus.CONFLICT);
        }

        MealBooking booking = new MealBooking();
        booking.setCollegeId(student.getCollegeId());
        booking.setHostelId(student.getHostelId());
        booking.setStudentId(student.getId());
        booking.setMealDate(req.mealDate());
        booking.setMealTypeId(mealType.getId());
        booking.setStatus(status);
        booking.setLocked(false);

        MealBooking saved = bookingRepository.save(booking);
        recordBookingAudit(saved.getId(), student.getId(), userId, null, status, "STUDENT", "Initial booking");
        auditService.record(student.getCollegeId(), userId, actorEmail,
                "CREATE_BOOKING", "MEAL_BOOKING", String.valueOf(saved.getId()),
                req.mealDate() + " " + mealType.getCode() + " -> " + status);

        notificationService.notifyUser(userId, student.getCollegeId(),
                "Meal Booking Confirmed",
                "Your " + mealType.getDisplayName() + " booking for " + req.mealDate() + " is saved as " + status + ".",
                "BOOKING_CONFIRMATION", "MEAL_BOOKING", saved.getId());

        return toDto(saved, mealType);
    }

    @Transactional
    public BookingDtos.BookingDto updateBooking(Long userId, String actorEmail, Long bookingId,
                                                BookingDtos.UpdateBookingRequest req) {
        StudentProfile student = getStudentByUser(userId);
        String status = validateStatus(req.status());

        MealBooking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BusinessException("Booking not found", HttpStatus.NOT_FOUND));
        if (!booking.getStudentId().equals(student.getId())) {
            throw new BusinessException("You cannot modify another student's booking", HttpStatus.FORBIDDEN);
        }

        MealType mealType = mealTypeRepository.findById(booking.getMealTypeId())
                .orElseThrow(() -> new BusinessException("Meal type not found", HttpStatus.NOT_FOUND));

        if (booking.isLocked() || isPastDeadline(student.getCollegeId(), booking.getMealDate(), mealType)) {
            throw new BusinessException(
                    "Booking cutoff deadline has passed. Submit an exception request to your warden.",
                    HttpStatus.LOCKED);
        }

        String prev = booking.getStatus();
        booking.setStatus(status);
        MealBooking saved = bookingRepository.save(booking);

        recordBookingAudit(saved.getId(), student.getId(), userId, prev, status, "STUDENT", "Updated before cutoff");
        auditService.record(student.getCollegeId(), userId, actorEmail,
                "UPDATE_BOOKING", "MEAL_BOOKING", String.valueOf(saved.getId()),
                prev + " -> " + status);

        return toDto(saved, mealType);
    }

    @Transactional(readOnly = true)
    public List<BookingDtos.BookingDto> getUpcomingBookings(Long userId, LocalDate start, LocalDate end) {
        StudentProfile student = getStudentByUser(userId);
        Map<Long, MealType> mealTypes = mealTypeMap();
        return bookingRepository.findByStudentIdAndMealDateBetweenOrderByMealDateAscMealTypeIdAsc(
                        student.getId(), start, end).stream()
                .map(b -> toDto(b, mealTypes.get(b.getMealTypeId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<BookingDtos.BookingDto> getBookingHistory(Long userId, int page, int size) {
        StudentProfile student = getStudentByUser(userId);
        Map<Long, MealType> mealTypes = mealTypeMap();
        Page<MealBooking> p = bookingRepository.findByStudentIdOrderByMealDateDescMealTypeIdAsc(
                student.getId(), PageRequest.of(page, size));
        List<BookingDtos.BookingDto> items = p.getContent().stream()
                .map(b -> toDto(b, mealTypes.get(b.getMealTypeId())))
                .toList();
        return new PagedResponse<>(items, p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages(), p.isLast());
    }

    @Transactional
    public BookingDtos.ExceptionDto submitException(Long userId, String actorEmail, BookingDtos.ExceptionRequest req) {
        StudentProfile student = getStudentByUser(userId);
        String requestedStatus = validateStatus(req.requestedStatus());
        MealType mealType = getMealType(req.mealTypeCode());

        BookingException ex = new BookingException();
        ex.setCollegeId(student.getCollegeId());
        ex.setHostelId(student.getHostelId());
        ex.setStudentId(student.getId());
        ex.setMealDate(req.mealDate());
        ex.setMealTypeId(mealType.getId());
        ex.setRequestedStatus(requestedStatus);
        ex.setStudentReason(req.reason().trim());
        ex.setApprovalStatus("PENDING");

        BookingException saved = exceptionRepository.save(ex);
        auditService.record(student.getCollegeId(), userId, actorEmail,
                "SUBMIT_BOOKING_EXCEPTION", "BOOKING_EXCEPTION", String.valueOf(saved.getId()),
                req.mealDate() + " " + mealType.getCode() + " -> " + requestedStatus);

        User u = userRepository.findById(userId).orElse(null);
        return new BookingDtos.ExceptionDto(
                saved.getId(), student.getId(), student.getStudentCode(),
                u != null ? u.getFullName() : "", student.getHostelId(),
                saved.getMealDate(), mealType.getCode(), saved.getRequestedStatus(),
                saved.getStudentReason(), saved.getApprovalStatus(),
                saved.getReviewReason(), saved.getReviewedAt(), saved.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<BookingDtos.ExceptionDto> getStudentExceptions(Long userId) {
        StudentProfile student = getStudentByUser(userId);
        Map<Long, MealType> mealTypes = mealTypeMap();
        User u = userRepository.findById(userId).orElse(null);
        return exceptionRepository.findByStudentIdOrderByCreatedAtDesc(student.getId()).stream()
                .map(ex -> new BookingDtos.ExceptionDto(
                        ex.getId(), student.getId(), student.getStudentCode(),
                        u != null ? u.getFullName() : "", student.getHostelId(),
                        ex.getMealDate(), mealTypes.get(ex.getMealTypeId()).getCode(),
                        ex.getRequestedStatus(), ex.getStudentReason(), ex.getApprovalStatus(),
                        ex.getReviewReason(), ex.getReviewedAt(), ex.getCreatedAt()))
                .toList();
    }

    public boolean isPastDeadline(Long collegeId, LocalDate mealDate, MealType mealType) {
        LocalDate today = timeProvider.today();
        if (mealDate.isBefore(today)) {
            return true;
        }
        if (mealDate.isAfter(today)) {
            return false;
        }
        MealSchedule schedule = scheduleRepository.findByCollegeIdAndMealTypeId(collegeId, mealType.getId())
                .orElse(null);
        if (schedule == null) {
            // Default safe cutoffs if schedule is not customized yet
            LocalTime defaultCutoff = switch (mealType.getCode()) {
                case "BREAKFAST" -> LocalTime.of(6, 0);
                case "LUNCH" -> LocalTime.of(9, 30);
                default -> LocalTime.of(16, 30);
            };
            return !timeProvider.nowTime().isBefore(defaultCutoff);
        }
        LocalDateTime mealStart = LocalDateTime.of(mealDate, schedule.getStartTime());
        LocalDateTime cutoffByMinutes = mealStart.minusMinutes(schedule.getBookingCutoffMinutesBefore());
        LocalDateTime cutoffBySameDay = LocalDateTime.of(mealDate, schedule.getSameDayCutoffTime());
        LocalDateTime effectiveCutoff = cutoffByMinutes.isBefore(cutoffBySameDay) ? cutoffByMinutes : cutoffBySameDay;
        return !timeProvider.nowDateTime().isBefore(effectiveCutoff);
    }

    public void recordBookingAudit(Long bookingId, Long studentId, Long changedByUserId,
                                   String prevStatus, String newStatus, String source, String reason) {
        MealBookingAudit audit = new MealBookingAudit();
        audit.setBookingId(bookingId);
        audit.setStudentId(studentId);
        audit.setChangedByUserId(changedByUserId);
        audit.setPreviousStatus(prevStatus);
        audit.setNewStatus(newStatus);
        audit.setChangeSource(source);
        audit.setReason(reason);
        bookingAuditRepository.save(audit);
    }

    private void validateBookingWindowAndDeadline(Long collegeId, LocalDate mealDate, MealType mealType) {
        LocalDate today = timeProvider.today();
        if (mealDate.isBefore(today)) {
            throw new BusinessException("Cannot book meals for past dates", HttpStatus.BAD_REQUEST);
        }
        if (mealDate.isAfter(today.plusDays(7))) {
            throw new BusinessException("Meals can only be booked up to 7 days in advance", HttpStatus.BAD_REQUEST);
        }
        if (isPastDeadline(collegeId, mealDate, mealType)) {
            throw new BusinessException(
                    "Booking cutoff deadline has passed for " + mealType.getDisplayName() + " on " + mealDate,
                    HttpStatus.LOCKED);
        }
    }

    private StudentProfile getStudentByUser(Long userId) {
        return studentRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException("Student profile not found", HttpStatus.NOT_FOUND));
    }

    private MealType getMealType(String code) {
        return mealTypeRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new BusinessException("Invalid meal type: " + code, HttpStatus.BAD_REQUEST));
    }

    private String validateStatus(String status) {
        String normalized = status.trim().toUpperCase();
        if (!"HAVING".equals(normalized) && !"NOT_HAVING".equals(normalized)) {
            throw new BusinessException("Status must be HAVING or NOT_HAVING", HttpStatus.BAD_REQUEST);
        }
        return normalized;
    }

    private Map<Long, MealType> mealTypeMap() {
        return mealTypeRepository.findAll().stream().collect(Collectors.toMap(MealType::getId, m -> m));
    }

    private BookingDtos.BookingDto toDto(MealBooking b, MealType mt) {
        return new BookingDtos.BookingDto(
                b.getId(), b.getMealDate(),
                mt != null ? mt.getCode() : "",
                mt != null ? mt.getDisplayName() : "",
                b.getStatus(),
                b.isLocked() || (mt != null && isPastDeadline(b.getCollegeId(), b.getMealDate(), mt)),
                b.getBookedAt(), b.getUpdatedAt(), b.getOverrideReason()
        );
    }
}
