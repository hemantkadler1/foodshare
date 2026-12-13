package com.foodshare.canteen;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "canteens")
public class Canteen {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "college_id", nullable = false)
    private Long collegeId;

    @Column(nullable = false, length = 32)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 300)
    private String location;

    @Column(precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "capacity_per_meal", nullable = false)
    private int capacityPerMeal = 500;

    @Column(name = "default_buffer_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal defaultBufferPercent = new BigDecimal("5.00");

    @Column(name = "default_non_responder_rate", nullable = false, precision = 5, scale = 4)
    private BigDecimal defaultNonResponderRate = new BigDecimal("0.7000");

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    protected void onUpdate() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public Long getCollegeId() { return collegeId; }
    public void setCollegeId(Long collegeId) { this.collegeId = collegeId; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
    public int getCapacityPerMeal() { return capacityPerMeal; }
    public void setCapacityPerMeal(int capacityPerMeal) { this.capacityPerMeal = capacityPerMeal; }
    public BigDecimal getDefaultBufferPercent() { return defaultBufferPercent; }
    public void setDefaultBufferPercent(BigDecimal defaultBufferPercent) { this.defaultBufferPercent = defaultBufferPercent; }
    public BigDecimal getDefaultNonResponderRate() { return defaultNonResponderRate; }
    public void setDefaultNonResponderRate(BigDecimal defaultNonResponderRate) { this.defaultNonResponderRate = defaultNonResponderRate; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
