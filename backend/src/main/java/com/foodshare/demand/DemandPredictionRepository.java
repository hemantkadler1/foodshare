package com.foodshare.demand;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DemandPredictionRepository extends JpaRepository<DemandPrediction, Long> {
    Optional<DemandPrediction> findByCanteenIdAndMealDateAndMealTypeId(Long canteenId, LocalDate mealDate, Long mealTypeId);
    List<DemandPrediction> findByCanteenIdAndMealDateOrderByMealTypeIdAsc(Long canteenId, LocalDate mealDate);
}
