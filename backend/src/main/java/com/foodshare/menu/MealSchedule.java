package com.foodshare.menu;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalTime;

@Entity
@Table(name = "meal_schedules")
public class MealSchedule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "college_id", nullable = false)
    private Long collegeId;

    @Column(name = "meal_type_id", nullable = false)
    private Long mealTypeId;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "booking_cutoff_minutes_before", nullable = false)
    private int bookingCutoffMinutesBefore = 180;

    @Column(name = "same_day_cutoff_time", nullable = false)
    private LocalTime sameDayCutoffTime;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    protected void onUpdate() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public Long getCollegeId() { return collegeId; }
    public void setCollegeId(Long collegeId) { this.collegeId = collegeId; }
    public Long getMealTypeId() { return mealTypeId; }
    public void setMealTypeId(Long mealTypeId) { this.mealTypeId = mealTypeId; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public int getBookingCutoffMinutesBefore() { return bookingCutoffMinutesBefore; }
    public void setBookingCutoffMinutesBefore(int bookingCutoffMinutesBefore) { this.bookingCutoffMinutesBefore = bookingCutoffMinutesBefore; }
    public LocalTime getSameDayCutoffTime() { return sameDayCutoffTime; }
    public void setSameDayCutoffTime(LocalTime sameDayCutoffTime) { this.sameDayCutoffTime = sameDayCutoffTime; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
