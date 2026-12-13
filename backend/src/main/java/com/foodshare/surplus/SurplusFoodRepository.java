package com.foodshare.surplus;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;

public interface SurplusFoodRepository extends JpaRepository<SurplusFood, Long> {
    List<SurplusFood> findByCanteenIdOrderByCreatedAtDesc(Long canteenId);
    List<SurplusFood> findByCollegeIdOrderByCreatedAtDesc(Long collegeId);
    long countByCanteenIdAndStatusIn(Long canteenId, List<String> statuses);
    List<SurplusFood> findBySafetyVerifiedTrueAndAvailablePortionsGreaterThanAndPickupDeadlineAfterOrderByPickupDeadlineAsc(
            int minPortions, Instant now);
}
