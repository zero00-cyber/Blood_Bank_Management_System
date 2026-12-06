package in.saksham.bloodbank.donor.dto;

import java.time.LocalDate;

import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.DonorAvailability;

public record AdminDonorResponse(
        Long donorId,
        String fullName,
        String email,
        String phone,
        BloodGroup bloodGroup,
        DonorAvailability availability,
        LocalDate lastDonationDate,
        int bankDonationCount) {
}
