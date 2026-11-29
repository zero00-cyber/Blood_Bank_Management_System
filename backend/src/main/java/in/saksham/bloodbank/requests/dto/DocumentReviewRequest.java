package in.saksham.bloodbank.requests.dto;

import in.saksham.bloodbank.domain.DocumentReviewStatus;
import jakarta.validation.constraints.NotNull;

public record DocumentReviewRequest(@NotNull DocumentReviewStatus status) {}
