package com.foodshare.hostel;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface HostelRepository extends JpaRepository<Hostel, Long> {
    List<Hostel> findByCollegeIdAndActiveTrue(Long collegeId);
    List<Hostel> findByCollegeId(Long collegeId);
    Optional<Hostel> findByIdAndCollegeId(Long id, Long collegeId);
    Optional<Hostel> findByCollegeIdAndCodeIgnoreCase(Long collegeId, String code);
}
