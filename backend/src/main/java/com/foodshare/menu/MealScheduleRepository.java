package com.foodshare.menu;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MealScheduleRepository extends JpaRepository<MealSchedule, Long> {
    List<MealSchedule> findByCollegeIdAndActiveTrue(Long collegeId);
    Optional<MealSchedule> findByCollegeIdAndMealTypeId(Long collegeId, Long mealTypeId);
}
