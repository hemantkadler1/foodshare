package com.foodshare.booking;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MealBookingRepository extends JpaRepository<MealBooking, Long> {
    Optional<MealBooking> findByStudentIdAndMealDateAndMealTypeId(Long studentId, LocalDate mealDate, Long mealTypeId);
    List<MealBooking> findByStudentIdAndMealDateBetweenOrderByMealDateAscMealTypeIdAsc(
            Long studentId, LocalDate start, LocalDate end);
    Page<MealBooking> findByStudentIdOrderByMealDateDescMealTypeIdAsc(Long studentId, Pageable pageable);
    List<MealBooking> findByHostelIdAndMealDateAndMealTypeId(Long hostelId, LocalDate mealDate, Long mealTypeId);
    List<MealBooking> findByHostelIdAndMealDate(Long hostelId, LocalDate mealDate);
    List<MealBooking> findByCollegeIdAndMealDateAndMealTypeId(Long collegeId, LocalDate mealDate, Long mealTypeId);
    List<MealBooking> findByCollegeIdAndMealDate(Long collegeId, LocalDate mealDate);
}
