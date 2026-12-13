package com.foodshare.preparation;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "food_preparation")
public class FoodPreparation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "college_id", nullable = false)
    private Long collegeId;

    @Column(name = "canteen_id", nullable = false)
    private Long canteenId;

    @Column(name = "meal_date", nullable = false)
    private LocalDate mealDate;

    @Column(name = "meal_type_id", nullable = false)
    private Long mealTypeId;

    @Column(name = "meal_name", nullable = false, length = 150)
    private String mealName;

    @Column(name = "menu_summary", length = 500)
    private String menuSummary;

    @Column(name = "planned_qty", nullable = false)
    private int plannedQty;

    @Column(name = "actual_prepared_qty", nullable = false)
    private int actualPreparedQty;

    @Column(name = "prepared_at", nullable = false)
    private Instant preparedAt;

    @Column(name = "kitchen_location", nullable = false, length = 150)
    private String kitchenLocation;

    @Column(name = "responsible_staff", nullable = false, length = 150)
    private String responsibleStaff;

    @Column(name = "recorded_by", nullable = false)
    private Long recordedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Long getCollegeId() { return collegeId; }
    public void setCollegeId(Long collegeId) { this.collegeId = collegeId; }
    public Long getCanteenId() { return canteenId; }
    public void setCanteenId(Long canteenId) { this.canteenId = canteenId; }
    public LocalDate getMealDate() { return mealDate; }
    public void setMealDate(LocalDate mealDate) { this.mealDate = mealDate; }
    public Long getMealTypeId() { return mealTypeId; }
    public void setMealTypeId(Long mealTypeId) { this.mealTypeId = mealTypeId; }
    public String getMealName() { return mealName; }
    public void setMealName(String mealName) { this.mealName = mealName; }
    public String getMenuSummary() { return menuSummary; }
    public void setMenuSummary(String menuSummary) { this.menuSummary = menuSummary; }
    public int getPlannedQty() { return plannedQty; }
    public void setPlannedQty(int plannedQty) { this.plannedQty = plannedQty; }
    public int getActualPreparedQty() { return actualPreparedQty; }
    public void setActualPreparedQty(int actualPreparedQty) { this.actualPreparedQty = actualPreparedQty; }
    public Instant getPreparedAt() { return preparedAt; }
    public void setPreparedAt(Instant preparedAt) { this.preparedAt = preparedAt; }
    public String getKitchenLocation() { return kitchenLocation; }
    public void setKitchenLocation(String kitchenLocation) { this.kitchenLocation = kitchenLocation; }
    public String getResponsibleStaff() { return responsibleStaff; }
    public void setResponsibleStaff(String responsibleStaff) { this.responsibleStaff = responsibleStaff; }
    public Long getRecordedBy() { return recordedBy; }
    public void setRecordedBy(Long recordedBy) { this.recordedBy = recordedBy; }
}
