package com.foodshare.student;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {
    Optional<StudentProfile> findByUserId(Long userId);
    List<StudentProfile> findByHostelIdAndActiveTrue(Long hostelId);
    Page<StudentProfile> findByHostelIdAndActiveTrue(Long hostelId, Pageable pageable);
    long countByHostelIdAndActiveTrue(Long hostelId);
    long countByCollegeIdAndActiveTrue(Long collegeId);
    List<StudentProfile> findByCollegeIdAndActiveTrue(Long collegeId);
    boolean existsByCollegeIdAndStudentCodeIgnoreCase(Long collegeId, String studentCode);
}
