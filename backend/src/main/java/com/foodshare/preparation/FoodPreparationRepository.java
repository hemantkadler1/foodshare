package com.foodshare.preparation;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface FoodPreparationRepository extends JpaRepository<FoodPreparation, Long> {
    List<FoodPreparation> findByCanteenIdAndMealDateOrderByPreparedAtDesc(Long canteenId, LocalDate mealDate);
    List<FoodPreparation> findByCollegeIdAndMealDateBetween(Long collegeId, LocalDate start, LocalDate end);
    List<FoodPreparation> findByCanteenIdOrderByMealDateDescPreparedAtDesc(Long canteenId);
}
