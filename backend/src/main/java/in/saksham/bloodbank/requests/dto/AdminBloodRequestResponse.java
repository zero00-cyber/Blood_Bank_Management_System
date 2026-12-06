package in.saksham.bloodbank.requests.dto;

import java.time.LocalDateTime;
import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.BloodComponent;
import in.saksham.bloodbank.domain.RequestStatus;

public record AdminBloodRequestResponse(Long id, String requesterName, String requesterEmail,
        String requesterPhone, BloodGroup bloodGroup, BloodComponent component, int unitsRequested, String hospitalName,
        String hospitalAddress, RequestStatus status, LocalDateTime createdAt,
        int unitsAvailable, int donorUnitsCommitted, int donorUnitsRemaining, int unitsAllocated) {}
