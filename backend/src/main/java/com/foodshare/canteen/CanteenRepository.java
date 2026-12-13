package com.foodshare.canteen;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CanteenRepository extends JpaRepository<Canteen, Long> {
    List<Canteen> findByCollegeIdAndActiveTrue(Long collegeId);
    Optional<Canteen> findByIdAndCollegeId(Long id, Long collegeId);
    Optional<Canteen> findByCollegeIdAndCodeIgnoreCase(Long collegeId, String code);
}
