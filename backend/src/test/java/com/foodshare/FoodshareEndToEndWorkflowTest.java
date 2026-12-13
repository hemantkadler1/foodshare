package com.foodshare;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodshare.canteen.Canteen;
import com.foodshare.canteen.CanteenAssignment;
import com.foodshare.canteen.CanteenAssignmentRepository;
import com.foodshare.canteen.CanteenRepository;
import com.foodshare.college.College;
import com.foodshare.college.CollegeRepository;
import com.foodshare.hostel.Hostel;
import com.foodshare.hostel.HostelRepository;
import com.foodshare.menu.MealSchedule;
import com.foodshare.menu.MealScheduleRepository;
import com.foodshare.menu.MealType;
import com.foodshare.menu.MealTypeRepository;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FoodshareEndToEndWorkflowTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired CollegeRepository collegeRepository;
    @Autowired HostelRepository hostelRepository;
    @Autowired CanteenRepository canteenRepository;
    @Autowired UserRepository userRepository;
    @Autowired RoleRepository roleRepository;
    @Autowired StudentProfileRepository studentRepository;
    @Autowired WardenAssignmentRepository wardenAssignmentRepository;
    @Autowired CanteenAssignmentRepository canteenAssignmentRepository;
    @Autowired OrganisationRepository organisationRepository;
    @Autowired OrganisationRequirementRepository requirementRepository;
    @Autowired MealTypeRepository mealTypeRepository;
    @Autowired MealScheduleRepository scheduleRepository;

    private String studentToken;
    private String wardenToken;
    private String canteenToken;
    private String ngoToken;
    private String adminToken;
    private Hostel hostelA;
    private Hostel hostelB;

    @BeforeEach
    void setup() throws Exception {
        if (collegeRepository.count() == 0) {
            College col = new College();
            col.setCode("TEST-COL");
            col.setName("Test Engineering College");
            col.setLatitude(new BigDecimal("28.5921"));
            col.setLongitude(new BigDecimal("77.0460"));
            col = collegeRepository.save(col);

            hostelA = new Hostel();
            hostelA.setCollegeId(col.getId());
            hostelA.setCode("H-A");
            hostelA.setName("Hostel Alpha");
            hostelA.setTotalCapacity(200);
            hostelA = hostelRepository.save(hostelA);

            hostelB = new Hostel();
            hostelB.setCollegeId(col.getId());
            hostelB.setCode("H-B");
            hostelB.setName("Hostel Beta");
            hostelB.setTotalCapacity(200);
            hostelB = hostelRepository.save(hostelB);

            Canteen canteen = new Canteen();
            canteen.setCollegeId(col.getId());
            canteen.setCode("C-1");
            canteen.setName("Central Canteen");
            canteen.setLatitude(new BigDecimal("28.5925"));
            canteen.setLongitude(new BigDecimal("77.0465"));
            canteen = canteenRepository.save(canteen);

            User stu = createUser(col.getId(), "e2e-student@test.edu", "Student One", "ROLE_STUDENT");
            StudentProfile sp = new StudentProfile();
            sp.setUserId(stu.getId());
            sp.setCollegeId(col.getId());
            sp.setHostelId(hostelA.getId());
            sp.setStudentCode("S001");
            sp.setDepartment("CSE");
            studentRepository.save(sp);

            User war = createUser(col.getId(), "e2e-warden@test.edu", "Warden A", "ROLE_WARDEN");
            WardenAssignment wa = new WardenAssignment();
            wa.setUserId(war.getId());
            wa.setCollegeId(col.getId());
            wa.setHostelId(hostelA.getId());
            wardenAssignmentRepository.save(wa);

            User cm = createUser(col.getId(), "e2e-canteen@test.edu", "Canteen Mgr", "ROLE_CANTEEN_MANAGER");
            CanteenAssignment ca = new CanteenAssignment();
            ca.setUserId(cm.getId());
            ca.setCollegeId(col.getId());
            ca.setCanteenId(canteen.getId());
            canteenAssignmentRepository.save(ca);

            createUser(col.getId(), "e2e-admin@test.edu", "Super Admin", "ROLE_SUPER_ADMIN");

            User ngoUser = createUser(null, "e2e-ngo@test.edu", "NGO Rep", "ROLE_ORGANISATION");
            Organisation org = new Organisation();
            org.setUserId(ngoUser.getId());
            org.setName("Hope Ashram");
            org.setCategory("ASHRAM");
            org.setContactPerson("NGO Rep");
            org.setMobileNumber("9999999999");
            org.setEmail("e2e-ngo@test.edu");
            org.setFullAddress("Near Campus");
            org.setLatitude(new BigDecimal("28.5800"));
            org.setLongitude(new BigDecimal("77.0550"));
            org.setRegistrationNumber("REG-100");
            org.setPeopleServed(100);
            org.setVerificationStatus("VERIFIED");
            org = organisationRepository.save(org);

            OrganisationRequirement req = new OrganisationRequirement();
            req.setOrganisationId(org.getId());
            req.setMaxDistanceKm(new BigDecimal("25.0"));
            requirementRepository.save(req);

            MealType lunch = mealTypeRepository.findByCodeIgnoreCase("LUNCH").orElseThrow();
            MealSchedule ms = new MealSchedule();
            ms.setCollegeId(col.getId());
            ms.setMealTypeId(lunch.getId());
            ms.setStartTime(LocalTime.of(12, 30));
            ms.setEndTime(LocalTime.of(14, 30));
            ms.setBookingCutoffMinutesBefore(180);
            ms.setSameDayCutoffTime(LocalTime.of(9, 30));
            scheduleRepository.save(ms);
        } else {
            hostelA = hostelRepository.findAll().get(0);
            hostelB = hostelRepository.findAll().get(1);
        }

        studentToken = login("e2e-student@test.edu");
        wardenToken = login("e2e-warden@test.edu");
        canteenToken = login("e2e-canteen@test.edu");
        ngoToken = login("e2e-ngo@test.edu");
        adminToken = login("e2e-admin@test.edu");
    }

    @Test
    void completeMealBookingToDonationHandoverWorkflow() throws Exception {
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        // 1. Student submits meal availability
        String bookingBody = """
                {"mealDate":"%s","mealTypeCode":"LUNCH","status":"HAVING"}
                """.formatted(tomorrow);
        mockMvc.perform(post("/api/v1/student/bookings")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("HAVING"));

        // Duplicate booking prevented
        mockMvc.perform(post("/api/v1/student/bookings")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingBody))
                .andExpect(status().isConflict());

        // 2. Warden verifies and submits hostel demand
        String demandSubmit = """
                {"hostelId":%d,"mealDate":"%s","mealTypeCode":"LUNCH","notes":"Verified"}
                """.formatted(hostelA.getId(), tomorrow);
        mockMvc.perform(post("/api/v1/warden/demand/submit")
                        .header("Authorization", "Bearer " + wardenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(demandSubmit))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.havingCount").value(1))
                .andExpect(jsonPath("$.summaryStatus").value("SUBMITTED"));

        // 3. Canteen estimates demand
        String estReq = """
                {"mealDate":"%s","mealTypeCode":"LUNCH","bufferPercent":5,"nonResponderRate":0.7}
                """.formatted(tomorrow);
        mockMvc.perform(post("/api/v1/canteen/demand/estimate")
                        .header("Authorization", "Bearer " + canteenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(estReq))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmedHaving").value(1));

        // 4. Canteen records actual food prepared (100) and meals served (60) -> 40 remaining
        String prepReq = """
                {"mealDate":"%s","mealTypeCode":"LUNCH","mealName":"Veg Thali","plannedQty":100,"actualPreparedQty":100,"kitchenLocation":"Main","responsibleStaff":"Chef"}
                """.formatted(tomorrow);
        MvcResult prepRes = mockMvc.perform(post("/api/v1/canteen/preparation")
                        .header("Authorization", "Bearer " + canteenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(prepReq))
                .andExpect(status().isCreated())
                .andReturn();
        long prepId = objectMapper.readTree(prepRes.getResponse().getContentAsString()).get("id").asLong();

        String consReq = """
                {"preparationId":%d,"mealsServed":60,"notes":"Normal turnout"}
                """.formatted(prepId);
        MvcResult consRes = mockMvc.perform(post("/api/v1/canteen/consumption")
                        .header("Authorization", "Bearer " + canteenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(consReq))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mealsRemaining").value(40))
                .andReturn();
        long consId = objectMapper.readTree(consRes.getResponse().getContentAsString()).get("id").asLong();

        // 5. Canteen records safe surplus (30 portions)
        String surplusReq = """
                {
                  "consumptionId":%d,
                  "foodName":"Veg Thali Surplus",
                  "foodCategory":"COOKED_MEALS",
                  "totalPortions":30,
                  "quantityDescription":"30 Meal Boxes",
                  "preparedAt":"%s",
                  "storageConditions":"Hot Bain Marie 65C",
                  "packagingDetails":"Sealed Steel Containers",
                  "collectionLocation":"Canteen Dispatch",
                  "pickupDeadline":"%s",
                  "dietaryInfo":"VEG",
                  "responsibleStaff":"Chef",
                  "safetyVerified":true
                }
                """.formatted(consId, Instant.now().minusSeconds(600), Instant.now().plusSeconds(7200));
        MvcResult surplusRes = mockMvc.perform(post("/api/v1/canteen/surplus")
                        .header("Authorization", "Bearer " + canteenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(surplusReq))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.availablePortions").value(30))
                .andReturn();
        long surplusId = objectMapper.readTree(surplusRes.getResponse().getContentAsString()).get("id").asLong();

        // 6. Nearby organisation receives notification and sees nearby surplus
        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", "Bearer " + ngoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        mockMvc.perform(get("/api/v1/organisations/nearby-donations")
                        .header("Authorization", "Bearer " + ngoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].surplusId").value(surplusId));

        // 7. Organisation accepts partial donation (20 of 30 portions)
        MvcResult acceptRes = mockMvc.perform(post("/api/v1/organisations/donations/" + surplusId + "/accept")
                        .header("Authorization", "Bearer " + ngoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestedPortions\":20,\"notes\":\"Van arriving\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestedPortions").value(20))
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andReturn();
        long requestId = objectMapper.readTree(acceptRes.getResponse().getContentAsString()).get("requestId").asLong();

        // Over-allocation check: requesting 15 when only 10 remain must fail with 409
        mockMvc.perform(post("/api/v1/organisations/donations/" + surplusId + "/accept")
                        .header("Authorization", "Bearer " + ngoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestedPortions\":15}"))
                .andExpect(status().isConflict());

        // 8. Organisation confirms receipt & handover
        mockMvc.perform(post("/api/v1/organisations/donations/" + requestId + "/confirm-receipt")
                        .header("Authorization", "Bearer " + ngoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"portionsDelivered\":20,\"handedOverBy\":\"Chef\",\"receivedBy\":\"NGO Rep\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // 9. Security & Isolation checks
        // Student cannot access warden dashboard
        mockMvc.perform(get("/api/v1/warden/dashboard")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Warden A cannot access Hostel B
        mockMvc.perform(get("/api/v1/warden/dashboard?hostelId=" + hostelB.getId())
                        .header("Authorization", "Bearer " + wardenToken))
                .andExpect(status().isForbidden());

        // Admin can view audit logs
        mockMvc.perform(get("/api/v1/admin/audit-logs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(org.hamcrest.Matchers.greaterThan(0)));

        assertThat(studentToken).isNotBlank();
    }

    private User createUser(Long collegeId, String email, String name, String roleName) {
        Role role = roleRepository.findByName(roleName).orElseThrow();
        User u = new User();
        u.setCollegeId(collegeId);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Password@123"));
        u.setFullName(name);
        u.getRoles().add(role);
        return userRepository.save(u);
    }

    private String login(String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Password@123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        return node.get("accessToken").asText();
    }
}
