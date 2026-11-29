package in.saksham.bloodbank.requests.dto;

import in.saksham.bloodbank.domain.RequestStatus;
import jakarta.validation.constraints.NotNull;

public record RequestStatusUpdateRequest(@NotNull RequestStatus status) {}
