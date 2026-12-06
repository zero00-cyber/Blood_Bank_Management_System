package in.saksham.bloodbank.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "blood_requests")
public class BloodRequest extends BaseEntity {

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "requester_profile_id", nullable = false)
    private UserProfile requester;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "blood_group", nullable = false, length = 20)
    private BloodGroup bloodGroup;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24, columnDefinition = "varchar(24) not null default 'WHOLE_BLOOD'")
    private BloodComponent component = BloodComponent.WHOLE_BLOOD;

    @Min(1)
    @Column(name = "units_requested", nullable = false)
    private int unitsRequested;

    @Min(0)
    @Column(name = "units_allocated", nullable = false, columnDefinition = "integer not null default 0")
    private int unitsAllocated;

    @NotBlank
    @Size(max = 160)
    @Column(name = "hospital_name", nullable = false, length = 160)
    private String hospitalName;

    @Size(max = 500)
    @Column(name = "hospital_address", length = 500)
    private String hospitalAddress;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private RequestStatus status = RequestStatus.SUBMITTED;

    protected BloodRequest() {
    }

    public BloodRequest(UserProfile requester, BloodGroup bloodGroup, int unitsRequested,
                        String hospitalName, String hospitalAddress) {
        this(requester, bloodGroup, BloodComponent.WHOLE_BLOOD, unitsRequested, hospitalName, hospitalAddress);
    }

    public BloodRequest(UserProfile requester, BloodGroup bloodGroup, BloodComponent component, int unitsRequested,
                        String hospitalName, String hospitalAddress) {
        this.requester = requester;
        this.bloodGroup = bloodGroup;
        this.component = component;
        this.unitsRequested = unitsRequested;
        this.hospitalName = hospitalName;
        this.hospitalAddress = hospitalAddress;
    }

    public UserProfile getRequester() { return requester; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public BloodComponent getComponent() { return component; }
    public int getUnitsRequested() { return unitsRequested; }
    public int getUnitsAllocated() { return unitsAllocated; }
    public String getHospitalName() { return hospitalName; }
    public String getHospitalAddress() { return hospitalAddress; }
    public RequestStatus getStatus() { return status; }

    public void setStatus(RequestStatus status) { this.status = status; }
    public void addUnitsAllocated(int units) {
        if (units < 0 || unitsAllocated + units > unitsRequested) {
            throw new IllegalArgumentException("Allocated units must be within the requested amount.");
        }
        unitsAllocated += units;
    }
}
