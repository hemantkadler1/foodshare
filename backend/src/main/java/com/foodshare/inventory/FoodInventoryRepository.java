package com.foodshare.inventory;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FoodInventoryRepository extends JpaRepository<FoodInventory, Long> {
    List<FoodInventory> findByCanteenIdOrderByItemNameAsc(Long canteenId);
}
