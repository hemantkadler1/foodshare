package com.foodshare.menu;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyMenuRepository extends JpaRepository<DailyMenu, Long> {
    List<DailyMenu> findByCollegeIdAndMenuDateBetweenOrderByMenuDateAscMealTypeIdAsc(
            Long collegeId, LocalDate start, LocalDate end);
    Optional<DailyMenu> findByCanteenIdAndMenuDateAndMealTypeId(
            Long canteenId, LocalDate menuDate, Long mealTypeId);
}
