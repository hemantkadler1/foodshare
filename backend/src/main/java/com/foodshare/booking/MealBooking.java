package com.foodshare.booking;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "meal_bookings",
       uniqueConstraints = @UniqueConstraint(name = "uq_booking_student_date_meal",
               columnNames = {"student_id", "meal_date", "meal_type_id"}))
public class MealBooking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "college_id", nullable = false)
    private Long collegeId;

    @Column(name = "hostel_id", nullable = false)
    private Long hostelId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "meal_date", nullable = false)
    private LocalDate mealDate;

    @Column(name = "meal_type_id", nullable = false)
    private Long mealTypeId;

    @Column(nullable = false, length = 20)
    private String status; // HAVING or NOT_HAVING

    @Column(nullable = false)
    private boolean locked = false;

    @Column(name = "booked_at", nullable = false, updatable = false)
    private Instant bookedAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(name = "override_by")
    private Long overrideBy;

    @Column(name = "override_reason", length = 500)
    private String overrideReason;

    @Version
    private Long version = 0L;

    @PreUpdate
    protected void onUpdate() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public Long getCollegeId() { return collegeId; }
    public void setCollegeId(Long collegeId) { this.collegeId = collegeId; }
    public Long getHostelId() { return hostelId; }
    public void setHostelId(Long hostelId) { this.hostelId = hostelId; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public LocalDate getMealDate() { return mealDate; }
    public void setMealDate(LocalDate mealDate) { this.mealDate = mealDate; }
    public Long getMealTypeId() { return mealTypeId; }
    public void setMealTypeId(Long mealTypeId) { this.mealTypeId = mealTypeId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; }
    public Instant getBookedAt() { return bookedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Long getOverrideBy() { return overrideBy; }
    public void setOverrideBy(Long overrideBy) { this.overrideBy = overrideBy; }
    public String getOverrideReason() { return overrideReason; }
    public void setOverrideReason(String overrideReason) { this.overrideReason = overrideReason; }
}
