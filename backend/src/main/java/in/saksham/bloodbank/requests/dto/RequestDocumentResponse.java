package in.saksham.bloodbank.requests.dto;

import java.time.LocalDateTime;
import in.saksham.bloodbank.domain.DocumentReviewStatus;

public record RequestDocumentResponse(Long id, Long requestId, String originalFilename,
        String contentType, DocumentReviewStatus reviewStatus, LocalDateTime uploadedAt) {}
