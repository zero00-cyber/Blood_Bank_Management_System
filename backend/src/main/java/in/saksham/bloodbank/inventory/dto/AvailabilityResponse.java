package in.saksham.bloodbank.inventory.dto;

import java.util.List;

import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.BloodComponent;
import in.saksham.bloodbank.inventory.AvailabilityResult;

public record AvailabilityResponse(
        BloodGroup bloodGroup,
        BloodComponent component,
        int unitsRequested,
        int unitsAvailable,
        AvailabilityResult result,
        boolean stockAvailable,
        boolean potentialDonorsAvailable,
        boolean sampleAlternatives,
        List<String> alternativeBanks) {
}
