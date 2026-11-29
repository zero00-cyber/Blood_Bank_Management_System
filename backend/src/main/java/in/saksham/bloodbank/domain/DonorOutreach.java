package in.saksham.bloodbank.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "donor_outreach")
public class DonorOutreach extends BaseEntity {
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "blood_request_id", nullable = false)
    private BloodRequest bloodRequest;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "donor_profile_id", nullable = false)
    private DonorProfile donor;
    @Column(nullable = false)
    private boolean contacted;
    @Column(nullable = false)
    private boolean screened;
    @Column(name = "donation_completed", nullable = false)
    private boolean donationCompleted;
    @Size(max = 500)
    @Column(length = 500)
    private String notes;

    protected DonorOutreach() {}
    public DonorOutreach(BloodRequest bloodRequest, DonorProfile donor, boolean contacted, boolean screened,
                         boolean donationCompleted, String notes) {
        this.bloodRequest = bloodRequest;
        this.donor = donor;
        this.contacted = contacted;
        this.screened = screened;
        this.donationCompleted = donationCompleted;
        this.notes = notes;
    }
    public BloodRequest getBloodRequest() { return bloodRequest; }
    public DonorProfile getDonor() { return donor; }
    public boolean isContacted() { return contacted; }
    public boolean isScreened() { return screened; }
    public boolean isDonationCompleted() { return donationCompleted; }
    public String getNotes() { return notes; }
}
