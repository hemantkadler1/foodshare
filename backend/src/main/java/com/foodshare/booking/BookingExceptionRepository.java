package com.foodshare.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BookingExceptionRepository extends JpaRepository<BookingException, Long> {
    List<BookingException> findByHostelIdAndApprovalStatusOrderByCreatedAtDesc(Long hostelId, String approvalStatus);
    List<BookingException> findByHostelIdOrderByCreatedAtDesc(Long hostelId);
    List<BookingException> findByStudentIdOrderByCreatedAtDesc(Long studentId);
}
