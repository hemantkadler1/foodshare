package com.foodshare.menu;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MealTypeRepository extends JpaRepository<MealType, Long> {
    Optional<MealType> findByCodeIgnoreCase(String code);
    List<MealType> findAllByOrderBySortOrderAsc();
}
