package in.saksham.bloodbank.requests;

import in.saksham.bloodbank.domain.BloodComponent;
import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.RequestStatus;

public record BloodRequestNotificationEvent(
        Long requestId,
        String requesterName,
        String requesterEmail,
        BloodGroup bloodGroup,
        BloodComponent component,
        int unitsRequested,
        String hospitalName,
        RequestStatus status,
        boolean newlySubmitted,
        String progressMessage) { }
