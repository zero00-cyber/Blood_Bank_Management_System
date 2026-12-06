package in.saksham.bloodbank.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

@Entity
@Table(name = "donor_request_replies", uniqueConstraints =
        @UniqueConstraint(name = "uk_donor_request_reply", columnNames = {"blood_request_id", "donor_profile_id"}))
public class DonorRequestReply extends BaseEntity {
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "blood_request_id", nullable = false)
    private BloodRequest bloodRequest;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "donor_profile_id", nullable = false)
    private DonorProfile donorProfile;

    @Column(nullable = false)
    private boolean accepted;

    @Column(name = "pledge_active", nullable = false, columnDefinition = "boolean not null default true")
    private boolean pledgeActive = true;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private DonorResponseReason reason;

    @Size(max = 500)
    @Column(length = 500)
    private String otherReason;

    private LocalDate donationDateElsewhere;

    protected DonorRequestReply() { }

    public DonorRequestReply(BloodRequest bloodRequest, DonorProfile donorProfile, boolean accepted,
                             DonorResponseReason reason, String otherReason, LocalDate donationDateElsewhere) {
        this.bloodRequest = bloodRequest;
        this.donorProfile = donorProfile;
        this.accepted = accepted;
        this.reason = reason;
        this.otherReason = otherReason;
        this.donationDateElsewhere = donationDateElsewhere;
    }

    public BloodRequest getBloodRequest() { return bloodRequest; }
    public DonorProfile getDonorProfile() { return donorProfile; }
    public boolean isAccepted() { return accepted; }
    public boolean isPledgeActive() { return pledgeActive; }
    public void setPledgeActive(boolean pledgeActive) { this.pledgeActive = pledgeActive; }
    public DonorResponseReason getReason() { return reason; }
    public String getOtherReason() { return otherReason; }
    public LocalDate getDonationDateElsewhere() { return donationDateElsewhere; }
}
