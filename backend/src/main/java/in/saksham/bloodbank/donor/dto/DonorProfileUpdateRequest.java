package in.saksham.bloodbank.donor.dto;

import java.time.LocalDate;

import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.DonorAvailability;
import in.saksham.bloodbank.domain.Gender;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

public record DonorProfileUpdateRequest(
        @NotNull BloodGroup bloodGroup,
        @NotNull DonorAvailability availability,
        @PastOrPresent LocalDate lastDonationDate,
        Gender gender) {
}
