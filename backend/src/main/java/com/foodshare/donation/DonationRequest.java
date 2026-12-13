package com.foodshare.donation;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "donation_requests")
public class DonationRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "surplus_food_id", nullable = false)
    private Long surplusFoodId;

    @Column(name = "organisation_id", nullable = false)
    private Long organisationId;

    @Column(name = "college_id", nullable = false)
    private Long collegeId;

    @Column(name = "requested_portions", nullable = false)
    private int requestedPortions;

    @Column(nullable = false, length = 30)
    private String status = "ACCEPTED"; // ACCEPTED, REJECTED, COMPLETED

    @Column(name = "scheduled_pickup_time")
    private Instant scheduledPickupTime;

    @Column(length = 500)
    private String notes;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    protected void onUpdate() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public Long getSurplusFoodId() { return surplusFoodId; }
    public void setSurplusFoodId(Long surplusFoodId) { this.surplusFoodId = surplusFoodId; }
    public Long getOrganisationId() { return organisationId; }
    public void setOrganisationId(Long organisationId) { this.organisationId = organisationId; }
    public Long getCollegeId() { return collegeId; }
    public void setCollegeId(Long collegeId) { this.collegeId = collegeId; }
    public int getRequestedPortions() { return requestedPortions; }
    public void setRequestedPortions(int requestedPortions) { this.requestedPortions = requestedPortions; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getScheduledPickupTime() { return scheduledPickupTime; }
    public void setScheduledPickupTime(Instant scheduledPickupTime) { this.scheduledPickupTime = scheduledPickupTime; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }
    public Instant getCreatedAt() { return createdAt; }
}
