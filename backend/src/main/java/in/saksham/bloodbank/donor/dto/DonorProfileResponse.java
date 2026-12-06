package in.saksham.bloodbank.donor.dto;

import java.time.LocalDate;

import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.DonorAvailability;

public record DonorProfileResponse(
        BloodGroup bloodGroup,
        DonorAvailability availability,
        LocalDate lastDonationDate,
        int bankDonationCount) {
}
