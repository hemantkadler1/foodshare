package com.foodshare.donation;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DonationHandoverRepository extends JpaRepository<DonationHandover, Long> {
    Optional<DonationHandover> findByDonationRequestId(Long donationRequestId);
}
