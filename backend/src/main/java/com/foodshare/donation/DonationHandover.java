package com.foodshare.donation;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "donation_handover")
public class DonationHandover {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "donation_request_id", nullable = false, unique = true)
    private Long donationRequestId;

    @Column(name = "surplus_food_id", nullable = false)
    private Long surplusFoodId;

    @Column(name = "organisation_id", nullable = false)
    private Long organisationId;

    @Column(name = "portions_delivered", nullable = false)
    private int portionsDelivered;

    @Column(name = "handed_over_by", nullable = false, length = 150)
    private String handedOverBy;

    @Column(name = "received_by", nullable = false, length = 150)
    private String receivedBy;

    @Column(name = "handover_time", nullable = false)
    private Instant handoverTime = Instant.now();

    @Column(name = "condition_notes", length = 500)
    private String conditionNotes;

    @Column(name = "confirmed_by_org", nullable = false)
    private boolean confirmedByOrg = true;

    public Long getId() { return id; }
    public Long getDonationRequestId() { return donationRequestId; }
    public void setDonationRequestId(Long donationRequestId) { this.donationRequestId = donationRequestId; }
    public Long getSurplusFoodId() { return surplusFoodId; }
    public void setSurplusFoodId(Long surplusFoodId) { this.surplusFoodId = surplusFoodId; }
    public Long getOrganisationId() { return organisationId; }
    public void setOrganisationId(Long organisationId) { this.organisationId = organisationId; }
    public int getPortionsDelivered() { return portionsDelivered; }
    public void setPortionsDelivered(int portionsDelivered) { this.portionsDelivered = portionsDelivered; }
    public String getHandedOverBy() { return handedOverBy; }
    public void setHandedOverBy(String handedOverBy) { this.handedOverBy = handedOverBy; }
    public String getReceivedBy() { return receivedBy; }
    public void setReceivedBy(String receivedBy) { this.receivedBy = receivedBy; }
    public Instant getHandoverTime() { return handoverTime; }
    public void setHandoverTime(Instant handoverTime) { this.handoverTime = handoverTime; }
    public String getConditionNotes() { return conditionNotes; }
    public void setConditionNotes(String conditionNotes) { this.conditionNotes = conditionNotes; }
    public boolean isConfirmedByOrg() { return confirmedByOrg; }
    public void setConfirmedByOrg(boolean confirmedByOrg) { this.confirmedByOrg = confirmedByOrg; }
}
