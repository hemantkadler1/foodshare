package com.foodshare.organisation;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OrganisationRepository extends JpaRepository<Organisation, Long> {
    Optional<Organisation> findByUserId(Long userId);
    List<Organisation> findByVerificationStatus(String status);
    List<Organisation> findAllByOrderByCreatedAtDesc();
}
