package com.foodshare.organisation;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "organisation_requirements")
public class OrganisationRequirement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organisation_id", nullable = false, unique = true)
    private Long organisationId;

    @Column(name = "preferred_food_categories", length = 255)
    private String preferredFoodCategories;

    @Column(name = "dietary_restrictions", length = 255)
    private String dietaryRestrictions;

    @Column(name = "min_portions")
    private Integer minPortions = 10;

    @Column(name = "max_portions")
    private Integer maxPortions = 500;

    @Column(name = "max_distance_km", precision = 6, scale = 2)
    private BigDecimal maxDistanceKm = new BigDecimal("25.00");

    @Column(name = "has_transport", nullable = false)
    private boolean hasTransport = true;

    public Long getId() { return id; }
    public Long getOrganisationId() { return organisationId; }
    public void setOrganisationId(Long organisationId) { this.organisationId = organisationId; }
    public String getPreferredFoodCategories() { return preferredFoodCategories; }
    public void setPreferredFoodCategories(String preferredFoodCategories) { this.preferredFoodCategories = preferredFoodCategories; }
    public String getDietaryRestrictions() { return dietaryRestrictions; }
    public void setDietaryRestrictions(String dietaryRestrictions) { this.dietaryRestrictions = dietaryRestrictions; }
    public Integer getMinPortions() { return minPortions; }
    public void setMinPortions(Integer minPortions) { this.minPortions = minPortions; }
    public Integer getMaxPortions() { return maxPortions; }
    public void setMaxPortions(Integer maxPortions) { this.maxPortions = maxPortions; }
    public BigDecimal getMaxDistanceKm() { return maxDistanceKm; }
    public void setMaxDistanceKm(BigDecimal maxDistanceKm) { this.maxDistanceKm = maxDistanceKm; }
    public boolean isHasTransport() { return hasTransport; }
    public void setHasTransport(boolean hasTransport) { this.hasTransport = hasTransport; }
}
