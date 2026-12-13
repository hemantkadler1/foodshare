package com.foodshare.organisation;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface OrganisationRequirementRepository extends JpaRepository<OrganisationRequirement, Long> {
    Optional<OrganisationRequirement> findByOrganisationId(Long organisationId);
}
