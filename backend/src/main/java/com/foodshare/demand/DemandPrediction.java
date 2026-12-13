package com.foodshare.demand;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "demand_predictions")
public class DemandPrediction {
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

    @Column(name = "total_students", nullable = false)
    private int totalStudents;

    @Column(name = "confirmed_having", nullable = false)
    private int confirmedHaving;

    @Column(name = "confirmed_not_having", nullable = false)
    private int confirmedNotHaving;

    @Column(name = "no_response_count", nullable = false)
    private int noResponseCount;

    @Column(name = "non_responder_participation_rate", nullable = false, precision = 5, scale = 4)
    private BigDecimal nonResponderParticipationRate;

    @Column(name = "estimated_additional_demand", nullable = false)
    private int estimatedAdditionalDemand;

    @Column(name = "total_estimated_demand", nullable = false)
    private int totalEstimatedDemand;

    @Column(name = "buffer_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal bufferPercent;

    @Column(name = "suggested_preparation_qty", nullable = false)
    private int suggestedPreparationQty;

    @Column(name = "overridden_qty")
    private Integer overriddenQty;

    @Column(name = "override_reason", length = 500)
    private String overrideReason;

    @Column(name = "confidence_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal confidenceScore = new BigDecimal("0.85");

    @Column(name = "formula_explanation", nullable = false, columnDefinition = "TEXT")
    private String formulaExplanation;

    @Column(name = "created_by")
    private Long createdBy;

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
    public int getTotalStudents() { return totalStudents; }
    public void setTotalStudents(int totalStudents) { this.totalStudents = totalStudents; }
    public int getConfirmedHaving() { return confirmedHaving; }
    public void setConfirmedHaving(int confirmedHaving) { this.confirmedHaving = confirmedHaving; }
    public int getConfirmedNotHaving() { return confirmedNotHaving; }
    public void setConfirmedNotHaving(int confirmedNotHaving) { this.confirmedNotHaving = confirmedNotHaving; }
    public int getNoResponseCount() { return noResponseCount; }
    public void setNoResponseCount(int noResponseCount) { this.noResponseCount = noResponseCount; }
    public BigDecimal getNonResponderParticipationRate() { return nonResponderParticipationRate; }
    public void setNonResponderParticipationRate(BigDecimal rate) { this.nonResponderParticipationRate = rate; }
    public int getEstimatedAdditionalDemand() { return estimatedAdditionalDemand; }
    public void setEstimatedAdditionalDemand(int estimatedAdditionalDemand) { this.estimatedAdditionalDemand = estimatedAdditionalDemand; }
    public int getTotalEstimatedDemand() { return totalEstimatedDemand; }
    public void setTotalEstimatedDemand(int totalEstimatedDemand) { this.totalEstimatedDemand = totalEstimatedDemand; }
    public BigDecimal getBufferPercent() { return bufferPercent; }
    public void setBufferPercent(BigDecimal bufferPercent) { this.bufferPercent = bufferPercent; }
    public int getSuggestedPreparationQty() { return suggestedPreparationQty; }
    public void setSuggestedPreparationQty(int suggestedPreparationQty) { this.suggestedPreparationQty = suggestedPreparationQty; }
    public Integer getOverriddenQty() { return overriddenQty; }
    public void setOverriddenQty(Integer overriddenQty) { this.overriddenQty = overriddenQty; }
    public String getOverrideReason() { return overrideReason; }
    public void setOverrideReason(String overrideReason) { this.overrideReason = overrideReason; }
    public BigDecimal getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(BigDecimal confidenceScore) { this.confidenceScore = confidenceScore; }
    public String getFormulaExplanation() { return formulaExplanation; }
    public void setFormulaExplanation(String formulaExplanation) { this.formulaExplanation = formulaExplanation; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
}
