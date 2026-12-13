package com.foodshare.canteen;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CanteenAssignmentRepository extends JpaRepository<CanteenAssignment, Long> {
    List<CanteenAssignment> findByUserIdAndActiveTrue(Long userId);
    Optional<CanteenAssignment> findByUserIdAndCanteenIdAndActiveTrue(Long userId, Long canteenId);
}
