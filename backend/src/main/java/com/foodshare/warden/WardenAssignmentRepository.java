package com.foodshare.warden;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface WardenAssignmentRepository extends JpaRepository<WardenAssignment, Long> {
    List<WardenAssignment> findByUserIdAndActiveTrue(Long userId);
    List<WardenAssignment> findByHostelIdAndActiveTrue(Long hostelId);
    Optional<WardenAssignment> findByUserIdAndHostelIdAndActiveTrue(Long userId, Long hostelId);
}
