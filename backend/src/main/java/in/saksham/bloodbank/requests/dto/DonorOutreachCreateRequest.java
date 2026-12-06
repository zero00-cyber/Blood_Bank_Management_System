package in.saksham.bloodbank.requests.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DonorOutreachCreateRequest(@NotNull Long donorProfileId, boolean contacted, boolean screened,
        boolean donationCompleted, boolean unableToDonate, @Size(max = 500) String notes) {}
