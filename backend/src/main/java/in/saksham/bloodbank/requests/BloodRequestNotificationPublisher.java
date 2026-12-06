package in.saksham.bloodbank.requests;

import in.saksham.bloodbank.domain.BloodRequest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class BloodRequestNotificationPublisher {
    private final ApplicationEventPublisher events;

    public BloodRequestNotificationPublisher(ApplicationEventPublisher events) {
        this.events = events;
    }

    public void statusChanged(BloodRequest request, boolean newlySubmitted) {
        publish(request, newlySubmitted, null);
    }

    public void progressChanged(BloodRequest request, String message) {
        publish(request, false, message);
    }

    private void publish(BloodRequest request, boolean newlySubmitted, String message) {
        var requester = request.getRequester();
        events.publishEvent(new BloodRequestNotificationEvent(request.getId(), requester.getFullName(),
                requester.getAccount().getEmail(), request.getBloodGroup(), request.getComponent(),
                request.getUnitsRequested(), request.getHospitalName(), request.getStatus(), newlySubmitted, message));
    }
}
