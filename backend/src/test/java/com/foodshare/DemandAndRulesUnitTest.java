package com.foodshare;

import com.foodshare.booking.BookingService;
import com.foodshare.canteen.Canteen;
import com.foodshare.canteen.CanteenRepository;
import com.foodshare.college.College;
import com.foodshare.college.CollegeRepository;
import com.foodshare.common.BusinessException;
import com.foodshare.demand.DemandEngineService;
import com.foodshare.menu.MealType;
import com.foodshare.menu.MealTypeRepository;
import com.foodshare.organisation.Organisation;
import com.foodshare.organisation.OrganisationDtos;
import com.foodshare.organisation.OrganisationRepository;
import com.foodshare.organisation.OrganisationService;
import com.foodshare.surplus.SurplusDtos;
import com.foodshare.surplus.SurplusService;
import com.foodshare.user.Role;
import com.foodshare.user.RoleRepository;
import com.foodshare.user.User;
import com.foodshare.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DemandAndRulesUnitTest {

    @Autowired DemandEngineService demandEngineService;
    @Autowired BookingService bookingService;
    @Autowired OrganisationService organisationService;
    @Autowired SurplusService surplusService;
    @Autowired CollegeRepository collegeRepository;
    @Autowired CanteenRepository canteenRepository;
    @Autowired MealTypeRepository mealTypeRepository;
    @Autowired OrganisationRepository organisationRepository;
    @Autowired UserRepository userRepository;
    @Autowired RoleRepository roleRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @Test
    void demandEstimationFormulaMatchesSpec() {
        College col = new College();
        col.setCode("UNIT-COL");
        col.setName("Unit College");
        col = collegeRepository.save(col);

        Canteen canteen = new Canteen();
        canteen.setCollegeId(col.getId());
        canteen.setCode("UNIT-CAN");
        canteen.setName("Unit Canteen");
        canteen.setDefaultBufferPercent(new BigDecimal("5.00"));
        canteen.setDefaultNonResponderRate(new BigDecimal("0.7000"));
        canteen = canteenRepository.save(canteen);

        DemandEngineService.DemandEstimateDto est = demandEngineService.calculateAndSave(
                canteen, LocalDate.now().plusDays(2), "LUNCH", null, null, 1L);

        assertThat(est.bufferPercent()).isEqualByComparingTo("5.00");
        assertThat(est.nonResponderRate()).isEqualByComparingTo("0.7000");
        assertThat(est.formulaExplanation()).contains("estimated; +5% buffer");
    }

    @Test
    void pastDateIsLockedByDeadlineCheck() {
        MealType lunch = mealTypeRepository.findByCodeIgnoreCase("LUNCH").orElseThrow();
        assertThat(bookingService.isPastDeadline(1L, LocalDate.now().minusDays(1), lunch)).isTrue();
    }

    @Test
    void unverifiedOrganisationCannotAcceptDonation() {
        Role orgRole = roleRepository.findByName("ROLE_ORGANISATION").orElseThrow();
        User u = new User();
        u.setEmail("unverified-ngo@test.edu");
        u.setPasswordHash(passwordEncoder.encode("Password@123"));
        u.setFullName("Pending NGO");
        u.getRoles().add(orgRole);
        u = userRepository.save(u);

        Organisation org = new Organisation();
        org.setUserId(u.getId());
        org.setName("Pending Ashram");
        org.setCategory("ASHRAM");
        org.setContactPerson("Rep");
        org.setMobileNumber("9876543210");
        org.setEmail("unverified-ngo@test.edu");
        org.setFullAddress("Address");
        org.setLatitude(new BigDecimal("28.58"));
        org.setLongitude(new BigDecimal("77.05"));
        org.setRegistrationNumber("REG-PENDING");
        org.setVerificationStatus("PENDING");
        organisationRepository.save(org);

        Long userId = u.getId();
        assertThatThrownBy(() -> organisationService.acceptDonation(
                userId, "unverified-ngo@test.edu", 1L,
                new OrganisationDtos.AcceptDonationRequest(5, Instant.now().plusSeconds(3600), null)))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }
}
