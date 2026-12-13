package com.foodshare.preparation;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "food_consumption")
public class FoodConsumption {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "college_id", nullable = false)
    private Long collegeId;

    @Column(name = "canteen_id", nullable = false)
    private Long canteenId;

    @Column(name = "preparation_id", nullable = false)
    private Long preparationId;

    @Column(name = "meal_date", nullable = false)
    private LocalDate mealDate;

    @Column(name = "meal_type_id", nullable = false)
    private Long mealTypeId;

    @Column(name = "meals_served", nullable = false)
    private int mealsServed;

    @Column(name = "meals_remaining", nullable = false)
    private int mealsRemaining;

    @Column(name = "actual_consumption_notes", length = 500)
    private String actualConsumptionNotes;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();

    @Column(name = "recorded_by", nullable = false)
    private Long recordedBy;

    public Long getId() { return id; }
    public Long getCollegeId() { return collegeId; }
    public void setCollegeId(Long collegeId) { this.collegeId = collegeId; }
    public Long getCanteenId() { return canteenId; }
    public void setCanteenId(Long canteenId) { this.canteenId = canteenId; }
    public Long getPreparationId() { return preparationId; }
    public void setPreparationId(Long preparationId) { this.preparationId = preparationId; }
    public LocalDate getMealDate() { return mealDate; }
    public void setMealDate(LocalDate mealDate) { this.mealDate = mealDate; }
    public Long getMealTypeId() { return mealTypeId; }
    public void setMealTypeId(Long mealTypeId) { this.mealTypeId = mealTypeId; }
    public int getMealsServed() { return mealsServed; }
    public void setMealsServed(int mealsServed) { this.mealsServed = mealsServed; }
    public int getMealsRemaining() { return mealsRemaining; }
    public void setMealsRemaining(int mealsRemaining) { this.mealsRemaining = mealsRemaining; }
    public String getActualConsumptionNotes() { return actualConsumptionNotes; }
    public void setActualConsumptionNotes(String actualConsumptionNotes) { this.actualConsumptionNotes = actualConsumptionNotes; }
    public Instant getRecordedAt() { return recordedAt; }
    public void setRecordedAt(Instant recordedAt) { this.recordedAt = recordedAt; }
    public Long getRecordedBy() { return recordedBy; }
    public void setRecordedBy(Long recordedBy) { this.recordedBy = recordedBy; }
}
