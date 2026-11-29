package in.saksham.bloodbank.requests.dto;

import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.BloodComponent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BloodRequestCreateRequest(
        @NotNull BloodGroup bloodGroup,
        @NotNull BloodComponent component,
        @Min(1) @jakarta.validation.constraints.Max(20) int unitsRequested,
        @NotBlank @Size(max = 160) String hospitalName) {}
