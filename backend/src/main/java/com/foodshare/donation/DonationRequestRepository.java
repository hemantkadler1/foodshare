package com.foodshare.donation;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DonationRequestRepository extends JpaRepository<DonationRequest, Long> {
    List<DonationRequest> findByOrganisationIdOrderByCreatedAtDesc(Long organisationId);
    List<DonationRequest> findByCollegeIdOrderByCreatedAtDesc(Long collegeId);
    List<DonationRequest> findBySurplusFoodIdOrderByCreatedAtDesc(Long surplusFoodId);
}
