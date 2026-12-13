package com.foodshare.config;

import com.foodshare.canteen.Canteen;
import com.foodshare.canteen.CanteenAssignment;
import com.foodshare.canteen.CanteenAssignmentRepository;
import com.foodshare.canteen.CanteenRepository;
import com.foodshare.college.College;
import com.foodshare.college.CollegeRepository;
import com.foodshare.hostel.Hostel;
import com.foodshare.hostel.HostelRepository;
import com.foodshare.hostel.HostelRoom;
import com.foodshare.hostel.HostelRoomRepository;
import com.foodshare.menu.*;
import com.foodshare.organisation.Organisation;
import com.foodshare.organisation.OrganisationRepository;
import com.foodshare.organisation.OrganisationRequirement;
import com.foodshare.organisation.OrganisationRequirementRepository;
import com.foodshare.student.StudentProfile;
import com.foodshare.student.StudentProfileRepository;
import com.foodshare.user.Role;
import com.foodshare.user.RoleRepository;
import com.foodshare.user.User;
import com.foodshare.user.UserRepository;
import com.foodshare.warden.WardenAssignment;
import com.foodshare.warden.WardenAssignmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Component
@Profile("dev")
public class DevDataSeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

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
    private final OrganisationRequirementRepository requirementRepository;
    private final MealTypeRepository mealTypeRepository;
    private final MealScheduleRepository scheduleRepository;
    private final DailyMenuRepository dailyMenuRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataSeeder(CollegeRepository collegeRepository,
                         HostelRepository hostelRepository,
                         HostelRoomRepository roomRepository,
                         CanteenRepository canteenRepository,
                         UserRepository userRepository,
                         RoleRepository roleRepository,
                         StudentProfileRepository studentRepository,
                         WardenAssignmentRepository wardenAssignmentRepository,
                         CanteenAssignmentRepository canteenAssignmentRepository,
                         OrganisationRepository organisationRepository,
                         OrganisationRequirementRepository requirementRepository,
                         MealTypeRepository mealTypeRepository,
                         MealScheduleRepository scheduleRepository,
                         DailyMenuRepository dailyMenuRepository,
                         PasswordEncoder passwordEncoder) {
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
        this.requirementRepository = requirementRepository;
        this.mealTypeRepository = mealTypeRepository;
        this.scheduleRepository = scheduleRepository;
        this.dailyMenuRepository = dailyMenuRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (collegeRepository.count() > 0) {
            return;
        }
        log.info("Seeding FOODSHARE dev environment data...");

        College college = new College();
        college.setCode("NIT-DEL");
        college.setName("National Institute of Technology Campus");
        college.setAddress("Sector 10, Dwarka");
        college.setCity("New Delhi");
        college.setState("Delhi");
        college.setLatitude(new BigDecimal("28.5921000"));
        college.setLongitude(new BigDecimal("77.0460000"));
        college.setContactEmail("admin@foodshare.edu");
        college = collegeRepository.save(college);

        Hostel h1 = new Hostel();
        h1.setCollegeId(college.getId());
        h1.setCode("BH-1");
        h1.setName("Aryabhatta Hostel");
        h1.setGenderType("BOYS");
        h1.setTotalCapacity(300);
        h1 = hostelRepository.save(h1);

        HostelRoom r101 = new HostelRoom();
        r101.setHostelId(h1.getId());
        r101.setRoomNumber("A-101");
        r101.setFloorNumber(1);
        r101 = roomRepository.save(r101);

        Canteen canteen = new Canteen();
        canteen.setCollegeId(college.getId());
        canteen.setCode("MAIN-MESS");
        canteen.setName("Central Campus Canteen");
        canteen.setLocation("Ground Floor, Student Activity Centre");
        canteen.setLatitude(new BigDecimal("28.5925000"));
        canteen.setLongitude(new BigDecimal("77.0465000"));
        canteen.setCapacityPerMeal(600);
        canteen = canteenRepository.save(canteen);

        User admin = createUser(college.getId(), "admin@foodshare.edu", "Dr. Kavita Rao", "ROLE_SUPER_ADMIN");
        User warden = createUser(college.getId(), "warden@foodshare.edu", "Prof. Rajesh Sharma", "ROLE_WARDEN");
        User canteenMgr = createUser(college.getId(), "canteen@foodshare.edu", "Suresh Nair", "ROLE_CANTEEN_MANAGER");
        User studentUser = createUser(college.getId(), "student@foodshare.edu", "Aarav Mehta", "ROLE_STUDENT");
        User ngoUser = createUser(null, "ngo@foodshare.edu", "Ananya Verma", "ROLE_ORGANISATION");

        WardenAssignment wa = new WardenAssignment();
        wa.setUserId(warden.getId());
        wa.setCollegeId(college.getId());
        wa.setHostelId(h1.getId());
        wardenAssignmentRepository.save(wa);

        CanteenAssignment ca = new CanteenAssignment();
        ca.setUserId(canteenMgr.getId());
        ca.setCollegeId(college.getId());
        ca.setCanteenId(canteen.getId());
        canteenAssignmentRepository.save(ca);

        StudentProfile sp = new StudentProfile();
        sp.setUserId(studentUser.getId());
        sp.setCollegeId(college.getId());
        sp.setHostelId(h1.getId());
        sp.setRoomId(r101.getId());
        sp.setStudentCode("2024CS001");
        sp.setDepartment("Computer Science");
        sp.setYearOfStudy(3);
        sp.setDietaryPreference("VEG");
        studentRepository.save(sp);

        Organisation org = new Organisation();
        org.setUserId(ngoUser.getId());
        org.setName("Seva Ashram & Old-Age Care");
        org.setCategory("ASHRAM");
        org.setContactPerson("Ananya Verma");
        org.setMobileNumber("+91-9876543210");
        org.setEmail("ngo@foodshare.edu");
        org.setFullAddress("Plot 14, Palam Vihar Road, New Delhi");
        org.setLatitude(new BigDecimal("28.5800000"));
        org.setLongitude(new BigDecimal("77.0550000"));
        org.setRegistrationNumber("DL/NGO/2021/4412");
        org.setPeopleServed(120);
        org.setVerificationStatus("VERIFIED");
        org.setVerifiedBy(admin.getId());
        org = organisationRepository.save(org);

        OrganisationRequirement req = new OrganisationRequirement();
        req.setOrganisationId(org.getId());
        req.setPreferredFoodCategories("COOKED_MEALS,GRAINS,DAIRY");
        req.setDietaryRestrictions("VEG");
        req.setMaxDistanceKm(new BigDecimal("25.00"));
        requirementRepository.save(req);

        MealType breakfast = mealTypeRepository.findByCodeIgnoreCase("BREAKFAST").orElseThrow();
        MealType lunch = mealTypeRepository.findByCodeIgnoreCase("LUNCH").orElseThrow();
        MealType dinner = mealTypeRepository.findByCodeIgnoreCase("DINNER").orElseThrow();

        saveSchedule(college.getId(), breakfast, LocalTime.of(7, 30), LocalTime.of(9, 30), 120, LocalTime.of(6, 0));
        saveSchedule(college.getId(), lunch, LocalTime.of(12, 30), LocalTime.of(14, 30), 180, LocalTime.of(9, 30));
        saveSchedule(college.getId(), dinner, LocalTime.of(19, 30), LocalTime.of(21, 30), 180, LocalTime.of(16, 30));

        LocalDate today = LocalDate.now();
        saveMenu(college.getId(), canteen.getId(), today, breakfast, "North Indian Breakfast", "Poha & Masala Chai", canteenMgr.getId());
        saveMenu(college.getId(), canteen.getId(), today, lunch, "Wholesome Veg Thali", "Dal Tadka, Jeera Rice & Roti", canteenMgr.getId());
        saveMenu(college.getId(), canteen.getId(), today, dinner, "Light Dinner", "Paneer Bhurji & Phulka", canteenMgr.getId());

        log.info("FOODSHARE dev seed complete.");
    }

    private User createUser(Long collegeId, String email, String name, String roleName) {
        Role role = roleRepository.findByName(roleName).orElseThrow();
        User u = new User();
        u.setCollegeId(collegeId);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Password@123"));
        u.setFullName(name);
        u.setActive(true);
        u.getRoles().add(role);
        return userRepository.save(u);
    }

    private void saveSchedule(Long collegeId, MealType mt, LocalTime start, LocalTime end, int mins, LocalTime cutoff) {
        MealSchedule ms = new MealSchedule();
        ms.setCollegeId(collegeId);
        ms.setMealTypeId(mt.getId());
        ms.setStartTime(start);
        ms.setEndTime(end);
        ms.setBookingCutoffMinutesBefore(mins);
        ms.setSameDayCutoffTime(cutoff);
        scheduleRepository.save(ms);
    }

    private void saveMenu(Long collegeId, Long canteenId, LocalDate date, MealType mt, String title, String itemName, Long userId) {
        DailyMenu dm = new DailyMenu();
        dm.setCollegeId(collegeId);
        dm.setCanteenId(canteenId);
        dm.setMenuDate(date);
        dm.setMealTypeId(mt.getId());
        dm.setTitle(title);
        dm.setPublished(true);
        dm.setCreatedBy(userId);
        MenuItem mi = new MenuItem();
        mi.setDailyMenu(dm);
        mi.setItemName(itemName);
        mi.setCategory("MAIN");
        mi.setDietaryInfo("VEG");
        mi.setAvailable(true);
        dm.getItems().add(mi);
        dailyMenuRepository.save(dm);
    }
}
