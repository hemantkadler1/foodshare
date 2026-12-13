package com.foodshare.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MealBookingAuditRepository extends JpaRepository<MealBookingAudit, Long> {
    List<MealBookingAudit> findByBookingIdOrderByChangedAtDesc(Long bookingId);
}
