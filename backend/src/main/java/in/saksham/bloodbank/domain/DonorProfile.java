package in.saksham.bloodbank.domain;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;

@Entity
@Table(name = "donor_profiles")
public class DonorProfile extends BaseEntity {

    @OneToOne(optional = false)
    @JoinColumn(name = "user_profile_id", nullable = false, unique = true)
    private UserProfile userProfile;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "blood_group", nullable = false, length = 20)
    private BloodGroup bloodGroup;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private DonorAvailability availability = DonorAvailability.AVAILABLE;

    private LocalDate lastDonationDate;

    @Min(0)
    @Column(name = "bank_donation_count", nullable = false, columnDefinition = "int not null default 0")
    private int bankDonationCount;

    protected DonorProfile() {
    }

    public DonorProfile(UserProfile userProfile, BloodGroup bloodGroup) {
        this.userProfile = userProfile;
        this.bloodGroup = bloodGroup;
    }

    public UserProfile getUserProfile() { return userProfile; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public DonorAvailability getAvailability() { return availability; }
    public LocalDate getLastDonationDate() { return lastDonationDate; }
    public int getBankDonationCount() { return bankDonationCount; }

    public void setBloodGroup(BloodGroup bloodGroup) { this.bloodGroup = bloodGroup; }
    public void setAvailability(DonorAvailability availability) { this.availability = availability; }
    public void setLastDonationDate(LocalDate lastDonationDate) { this.lastDonationDate = lastDonationDate; }
    public void setBankDonationCount(int bankDonationCount) { this.bankDonationCount = bankDonationCount; }
}
