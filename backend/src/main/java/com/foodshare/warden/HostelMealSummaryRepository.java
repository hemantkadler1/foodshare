package com.foodshare.warden;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface HostelMealSummaryRepository extends JpaRepository<HostelMealSummary, Long> {
    Optional<HostelMealSummary> findByHostelIdAndMealDateAndMealTypeId(Long hostelId, LocalDate mealDate, Long mealTypeId);
    List<HostelMealSummary> findByCollegeIdAndMealDateAndMealTypeId(Long collegeId, LocalDate mealDate, Long mealTypeId);
    List<HostelMealSummary> findByHostelIdAndMealDateOrderByMealTypeIdAsc(Long hostelId, LocalDate mealDate);
}
