package com.foodshare.surplus;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "surplus_food")
public class SurplusFood {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "college_id", nullable = false)
    private Long collegeId;

    @Column(name = "canteen_id", nullable = false)
    private Long canteenId;

    @Column(name = "consumption_id")
    private Long consumptionId;

    @Column(name = "food_name", nullable = false, length = 150)
    private String foodName;

    @Column(name = "food_category", nullable = false, length = 60)
    private String foodCategory;

    @Column(name = "total_portions", nullable = false)
    private int totalPortions;

    @Column(name = "available_portions", nullable = false)
    private int availablePortions;

    @Column(name = "quantity_description", nullable = false, length = 100)
    private String quantityDescription;

    @Column(name = "prepared_at", nullable = false)
    private Instant preparedAt;

    @Column(name = "storage_conditions", nullable = false, length = 255)
    private String storageConditions;

    @Column(name = "packaging_details", nullable = false, length = 255)
    private String packagingDetails;

    @Column(name = "collection_location", nullable = false, length = 255)
    private String collectionLocation;

    @Column(name = "pickup_deadline", nullable = false)
    private Instant pickupDeadline;

    @Column(name = "dietary_info", nullable = false, length = 50)
    private String dietaryInfo = "VEG";

    @Column(name = "responsible_staff", nullable = false, length = 150)
    private String responsibleStaff;

    @Column(name = "safety_verified", nullable = false)
    private boolean safetyVerified = false;

    @Column(name = "safety_notes", length = 500)
    private String safetyNotes;

    @Column(name = "verified_by")
    private Long verifiedBy;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(nullable = false, length = 30)
    private String status = "AVAILABLE"; // AVAILABLE, PARTIALLY_ALLOCATED, ALLOCATED, COMPLETED, EXPIRED, REJECTED_SAFETY

    @Version
    private Long version = 0L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Long getCollegeId() { return collegeId; }
    public void setCollegeId(Long collegeId) { this.collegeId = collegeId; }
    public Long getCanteenId() { return canteenId; }
    public void setCanteenId(Long canteenId) { this.canteenId = canteenId; }
    public Long getConsumptionId() { return consumptionId; }
    public void setConsumptionId(Long consumptionId) { this.consumptionId = consumptionId; }
    public String getFoodName() { return foodName; }
    public void setFoodName(String foodName) { this.foodName = foodName; }
    public String getFoodCategory() { return foodCategory; }
    public void setFoodCategory(String foodCategory) { this.foodCategory = foodCategory; }
    public int getTotalPortions() { return totalPortions; }
    public void setTotalPortions(int totalPortions) { this.totalPortions = totalPortions; }
    public int getAvailablePortions() { return availablePortions; }
    public void setAvailablePortions(int availablePortions) { this.availablePortions = availablePortions; }
    public String getQuantityDescription() { return quantityDescription; }
    public void setQuantityDescription(String quantityDescription) { this.quantityDescription = quantityDescription; }
    public Instant getPreparedAt() { return preparedAt; }
    public void setPreparedAt(Instant preparedAt) { this.preparedAt = preparedAt; }
    public String getStorageConditions() { return storageConditions; }
    public void setStorageConditions(String storageConditions) { this.storageConditions = storageConditions; }
    public String getPackagingDetails() { return packagingDetails; }
    public void setPackagingDetails(String packagingDetails) { this.packagingDetails = packagingDetails; }
    public String getCollectionLocation() { return collectionLocation; }
    public void setCollectionLocation(String collectionLocation) { this.collectionLocation = collectionLocation; }
    public Instant getPickupDeadline() { return pickupDeadline; }
    public void setPickupDeadline(Instant pickupDeadline) { this.pickupDeadline = pickupDeadline; }
    public String getDietaryInfo() { return dietaryInfo; }
    public void setDietaryInfo(String dietaryInfo) { this.dietaryInfo = dietaryInfo; }
    public String getResponsibleStaff() { return responsibleStaff; }
    public void setResponsibleStaff(String responsibleStaff) { this.responsibleStaff = responsibleStaff; }
    public boolean isSafetyVerified() { return safetyVerified; }
    public void setSafetyVerified(boolean safetyVerified) { this.safetyVerified = safetyVerified; }
    public String getSafetyNotes() { return safetyNotes; }
    public void setSafetyNotes(String safetyNotes) { this.safetyNotes = safetyNotes; }
    public Long getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(Long verifiedBy) { this.verifiedBy = verifiedBy; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(Instant verifiedAt) { this.verifiedAt = verifiedAt; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
}
