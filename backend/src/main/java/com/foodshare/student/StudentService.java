package com.foodshare.student;

import com.foodshare.booking.BookingDtos;
import com.foodshare.booking.BookingService;
import com.foodshare.booking.MealBooking;
import com.foodshare.booking.MealBookingRepository;
import com.foodshare.college.College;
import com.foodshare.college.CollegeRepository;
import com.foodshare.common.BusinessException;
import com.foodshare.common.TimeProvider;
import com.foodshare.hostel.Hostel;
import com.foodshare.hostel.HostelRepository;
import com.foodshare.hostel.HostelRoom;
import com.foodshare.hostel.HostelRoomRepository;
import com.foodshare.menu.*;
import com.foodshare.notification.NotificationService;
import com.foodshare.user.User;
import com.foodshare.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class StudentService {
    private final StudentProfileRepository studentRepository;
    private final UserRepository userRepository;
    private final CollegeRepository collegeRepository;
    private final HostelRepository hostelRepository;
    private final HostelRoomRepository roomRepository;
    private final MealTypeRepository mealTypeRepository;
    private final MealScheduleRepository scheduleRepository;
    private final DailyMenuRepository dailyMenuRepository;
    private final MealBookingRepository bookingRepository;
    private final BookingService bookingService;
    private final NotificationService notificationService;
    private final TimeProvider timeProvider;

    public StudentService(StudentProfileRepository studentRepository,
                          UserRepository userRepository,
                          CollegeRepository collegeRepository,
                          HostelRepository hostelRepository,
                          HostelRoomRepository roomRepository,
                          MealTypeRepository mealTypeRepository,
                          MealScheduleRepository scheduleRepository,
                          DailyMenuRepository dailyMenuRepository,
                          MealBookingRepository bookingRepository,
                          BookingService bookingService,
                          NotificationService notificationService,
                          TimeProvider timeProvider) {
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.collegeRepository = collegeRepository;
        this.hostelRepository = hostelRepository;
        this.roomRepository = roomRepository;
        this.mealTypeRepository = mealTypeRepository;
        this.scheduleRepository = scheduleRepository;
        this.dailyMenuRepository = dailyMenuRepository;
        this.bookingRepository = bookingRepository;
        this.bookingService = bookingService;
        this.notificationService = notificationService;
        this.timeProvider = timeProvider;
    }

    @Transactional(readOnly = true)
    public StudentDtos.StudentDashboardDto getDashboard(Long userId) {
        StudentProfile sp = getProfileEntity(userId);
        StudentDtos.StudentProfileDto profileDto = buildProfileDto(sp);
        LocalDate today = timeProvider.today();
        List<StudentDtos.MealSlotDto> slots = getMealSlots(userId, today, today.plusDays(6));

        List<StudentDtos.MealSlotDto> todayMeals = slots.stream()
                .filter(s -> s.mealDate().equals(today))
                .toList();

        int pending = (int) slots.stream()
                .filter(s -> "PENDING".equals(s.bookingStatus()) && !s.locked())
                .count();

        List<BookingDtos.BookingDto> upcoming = bookingService.getUpcomingBookings(userId, today, today.plusDays(7));
        long unread = notificationService.getUnreadCount(userId);

        return new StudentDtos.StudentDashboardDto(profileDto, today, todayMeals, pending, unread, upcoming);
    }

    @Transactional(readOnly = true)
    public List<StudentDtos.MealSlotDto> getMealSlots(Long userId, LocalDate start, LocalDate end) {
        StudentProfile sp = getProfileEntity(userId);
        List<MealType> mealTypes = mealTypeRepository.findAllByOrderBySortOrderAsc();
        Map<Long, MealSchedule> scheduleMap = scheduleRepository.findByCollegeIdAndActiveTrue(sp.getCollegeId())
                .stream().collect(Collectors.toMap(MealSchedule::getMealTypeId, s -> s));

        Map<String, DailyMenu> menuMap = dailyMenuRepository
                .findByCollegeIdAndMenuDateBetweenOrderByMenuDateAscMealTypeIdAsc(sp.getCollegeId(), start, end)
                .stream()
                .collect(Collectors.toMap(
                        m -> m.getMenuDate() + "_" + m.getMealTypeId(),
                        m -> m,
                        (a, b) -> a));

        Map<String, MealBooking> bookingMap = bookingRepository
                .findByStudentIdAndMealDateBetweenOrderByMealDateAscMealTypeIdAsc(sp.getId(), start, end)
                .stream()
                .collect(Collectors.toMap(b -> b.getMealDate() + "_" + b.getMealTypeId(), b -> b));

        List<StudentDtos.MealSlotDto> result = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            for (MealType mt : mealTypes) {
                MealSchedule sch = scheduleMap.get(mt.getId());
                LocalTime startTime = sch != null ? sch.getStartTime() : defaultStartTime(mt.getCode());
                LocalTime endTime = sch != null ? sch.getEndTime() : startTime.plusHours(2);
                LocalTime cutoff = sch != null ? sch.getSameDayCutoffTime() : startTime.minusHours(2);

                String key = d + "_" + mt.getId();
                MealBooking booking = bookingMap.get(key);
                boolean locked = (booking != null && booking.isLocked())
                        || bookingService.isPastDeadline(sp.getCollegeId(), d, mt);

                DailyMenu menu = menuMap.get(key);
                List<StudentDtos.MenuItemView> items = menu == null ? List.of() : menu.getItems().stream()
                        .map(i -> new StudentDtos.MenuItemView(i.getId(), i.getItemName(), i.getCategory(),
                                i.getDietaryInfo(), i.getAllergens(), i.getCalories(), i.isAvailable()))
                        .toList();

                result.add(new StudentDtos.MealSlotDto(
                        d, mt.getCode(), mt.getDisplayName(), startTime, endTime, cutoff, locked,
                        booking != null ? booking.getId() : null,
                        booking != null ? booking.getStatus() : "PENDING",
                        menu != null ? menu.getTitle() : null,
                        items
                ));
            }
        }
        return result;
    }

    @Transactional(readOnly = true)
    public StudentDtos.StudentProfileDto getProfile(Long userId) {
        return buildProfileDto(getProfileEntity(userId));
    }

    @Transactional
    public StudentDtos.StudentProfileDto updateDietary(Long userId, StudentDtos.UpdateDietaryRequest req) {
        StudentProfile sp = getProfileEntity(userId);
        if (req.dietaryPreference() != null && !req.dietaryPreference().isBlank()) {
            sp.setDietaryPreference(req.dietaryPreference().trim().toUpperCase());
        }
        sp.setAllergies(req.allergies());
        studentRepository.save(sp);
        return buildProfileDto(sp);
    }

    private StudentProfile getProfileEntity(Long userId) {
        return studentRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException("Student profile not found", HttpStatus.NOT_FOUND));
    }

    private StudentDtos.StudentProfileDto buildProfileDto(StudentProfile sp) {
        User u = userRepository.findById(sp.getUserId()).orElse(null);
        College c = collegeRepository.findById(sp.getCollegeId()).orElse(null);
        Hostel h = hostelRepository.findById(sp.getHostelId()).orElse(null);
        HostelRoom r = sp.getRoomId() != null ? roomRepository.findById(sp.getRoomId()).orElse(null) : null;
        return new StudentDtos.StudentProfileDto(
                sp.getId(),
                sp.getStudentCode(),
                u != null ? u.getFullName() : "",
                u != null ? u.getEmail() : "",
                u != null ? u.getPhone() : "",
                c != null ? c.getName() : "",
                h != null ? h.getName() : "",
                r != null ? r.getRoomNumber() : "Unassigned",
                sp.getDepartment(),
                sp.getYearOfStudy(),
                sp.getDietaryPreference(),
                sp.getAllergies()
        );
    }

    private LocalTime defaultStartTime(String code) {
        return switch (code) {
            case "BREAKFAST" -> LocalTime.of(7, 30);
            case "LUNCH" -> LocalTime.of(12, 30);
            default -> LocalTime.of(19, 30);
        };
    }
}
