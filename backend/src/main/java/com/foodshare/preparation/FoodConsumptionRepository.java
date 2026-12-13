package com.foodshare.preparation;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface FoodConsumptionRepository extends JpaRepository<FoodConsumption, Long> {
    List<FoodConsumption> findByCanteenIdAndMealDateOrderByRecordedAtDesc(Long canteenId, LocalDate mealDate);
    List<FoodConsumption> findByCollegeIdAndMealDateBetween(Long collegeId, LocalDate start, LocalDate end);
    List<FoodConsumption> findByCanteenIdOrderByMealDateDescRecordedAtDesc(Long canteenId);
}
