package in.saksham.bloodbank.requests.dto;

import java.time.LocalDateTime;
import in.saksham.bloodbank.domain.BloodGroup;

public record DonorOutreachResponse(Long id, Long requestId, Long donorProfileId, String donorName,
        String donorEmail, String donorPhone, BloodGroup bloodGroup, boolean contacted, boolean screened,
        boolean donationCompleted, String notes, LocalDateTime updatedAt) {}
