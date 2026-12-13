package com.foodshare.hostel;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface HostelRoomRepository extends JpaRepository<HostelRoom, Long> {
    List<HostelRoom> findByHostelId(Long hostelId);
    Optional<HostelRoom> findByHostelIdAndRoomNumberIgnoreCase(Long hostelId, String roomNumber);
}
