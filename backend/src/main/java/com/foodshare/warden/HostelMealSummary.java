package com.foodshare.warden;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "hostel_meal_summaries")
public class HostelMealSummary {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "college_id", nullable = false)
    private Long collegeId;

    @Column(name = "hostel_id", nullable = false)
    private Long hostelId;

    @Column(name = "meal_date", nullable = false)
    private LocalDate mealDate;

    @Column(name = "meal_type_id", nullable = false)
    private Long mealTypeId;

    @Column(name = "total_students", nullable = false)
    private int totalStudents;

    @Column(name = "having_count", nullable = false)
    private int havingCount;

    @Column(name = "not_having_count", nullable = false)
    private int notHavingCount;

    @Column(name = "no_response_count", nullable = false)
    private int noResponseCount;

    @Column(nullable = false, length = 20)
    private String status = "DRAFT"; // DRAFT, SUBMITTED

    @Column(name = "submitted_by")
    private Long submittedBy;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(length = 500)
    private String notes;

    public Long getId() { return id; }
    public Long getCollegeId() { return collegeId; }
    public void setCollegeId(Long collegeId) { this.collegeId = collegeId; }
    public Long getHostelId() { return hostelId; }
    public void setHostelId(Long hostelId) { this.hostelId = hostelId; }
    public LocalDate getMealDate() { return mealDate; }
    public void setMealDate(LocalDate mealDate) { this.mealDate = mealDate; }
    public Long getMealTypeId() { return mealTypeId; }
    public void setMealTypeId(Long mealTypeId) { this.mealTypeId = mealTypeId; }
    public int getTotalStudents() { return totalStudents; }
    public void setTotalStudents(int totalStudents) { this.totalStudents = totalStudents; }
    public int getHavingCount() { return havingCount; }
    public void setHavingCount(int havingCount) { this.havingCount = havingCount; }
    public int getNotHavingCount() { return notHavingCount; }
    public void setNotHavingCount(int notHavingCount) { this.notHavingCount = notHavingCount; }
    public int getNoResponseCount() { return noResponseCount; }
    public void setNoResponseCount(int noResponseCount) { this.noResponseCount = noResponseCount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getSubmittedBy() { return submittedBy; }
    public void setSubmittedBy(Long submittedBy) { this.submittedBy = submittedBy; }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
