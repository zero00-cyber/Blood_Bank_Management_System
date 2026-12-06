package in.saksham.bloodbank.requests;

import in.saksham.bloodbank.domain.DonorAvailability;
import in.saksham.bloodbank.domain.DonorProfile;
import in.saksham.bloodbank.domain.DonorRequestReply;
import in.saksham.bloodbank.domain.DonorResponseReason;
import in.saksham.bloodbank.domain.RequestStatus;
import in.saksham.bloodbank.domain.BloodComponent;
import in.saksham.bloodbank.inventory.InventoryService;
import in.saksham.bloodbank.domain.Gender;
import in.saksham.bloodbank.repository.BloodRequestRepository;
import in.saksham.bloodbank.repository.DonorProfileRepository;
import in.saksham.bloodbank.repository.DonorRequestReplyRepository;
import in.saksham.bloodbank.repository.UserProfileRepository;
import in.saksham.bloodbank.requests.dto.DonorRequestReplyInput;
import in.saksham.bloodbank.requests.DonorRequestProgressService;
import in.saksham.bloodbank.requests.BloodRequestNotificationPublisher;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DonorRequestReplyService {
    private final UserProfileRepository profiles;
    private final DonorProfileRepository donors;
    private final BloodRequestRepository requests;
    private final DonorRequestReplyRepository replies;
    private final InventoryService inventory;
    private final DonorRequestProgressService progress;
    private final BloodRequestNotificationPublisher notifications;

    public DonorRequestReplyService(UserProfileRepository profiles, DonorProfileRepository donors,
                                    BloodRequestRepository requests, DonorRequestReplyRepository replies,
                                    InventoryService inventory, DonorRequestProgressService progress,
                                    BloodRequestNotificationPublisher notifications) {
        this.profiles = profiles;
        this.donors = donors;
        this.requests = requests;
        this.replies = replies;
        this.inventory = inventory;
        this.progress = progress;
        this.notifications = notifications;
    }

    @Transactional
    public DonorRequestReply respond(Long accountId, Long requestId, DonorRequestReplyInput input) {
        var request = requests.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blood request was not found."));
        var profile = profiles.findByAccountId(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User profile was not found."));
        DonorProfile donor = donors.findByUserProfileId(profile.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Add donor details before responding."));
        if (request.getComponent() != BloodComponent.WHOLE_BLOOD
                || (request.getStatus() != RequestStatus.SUBMITTED && request.getStatus() != RequestStatus.UNDER_REVIEW
                    && request.getStatus() != RequestStatus.APPROVED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This donor request is no longer open for replies.");
        }
        if (inventory.availableUnits(request.getBloodGroup(), request.getComponent()) >= request.getUnitsRequested()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Inventory now covers this request; donor responses are no longer needed.");
        }
        int unitsStillNeededBeforeReply = progress.unitsStillNeeded(request);
        if (unitsStillNeededBeforeReply == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Enough donors have already committed for the remaining units.");
        }
        if (donor.getAvailability() != DonorAvailability.AVAILABLE || donor.getBloodGroup() != request.getBloodGroup()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This request is no longer a match for your available donor profile.");
        }
        if (replies.findByBloodRequestIdAndDonorProfileId(requestId, donor.getId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already replied to this request.");
        }

        DonorResponseReason reason = input.reason();
        String other = input.otherReason() == null ? null : input.otherReason().trim();
        if (input.accepted()) {
            if (reason != null || other != null || input.donationDateElsewhere() != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An acceptance does not need a rejection reason.");
            }
        } else {
            if (reason == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a reason for declining.");
            if (reason == DonorResponseReason.OTHER && (other == null || other.isBlank())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter the reason.");
            }
            if (reason != DonorResponseReason.OTHER && other != null && !other.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Other details are only used with Other.");
            }
            if (reason == DonorResponseReason.RECENT_DONATION_ELSEWHERE && input.donationDateElsewhere() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter the recent donation date.");
            }
            if (reason != DonorResponseReason.RECENT_DONATION_ELSEWHERE && input.donationDateElsewhere() != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A donation date is only needed for a recent donation.");
            }
            if (reason == DonorResponseReason.MENSTRUATING && profile.getGender() != Gender.FEMALE) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This reason is available for profiles marked Female.");
            }
            if (reason == DonorResponseReason.RECENT_DONATION_ELSEWHERE) {
                donor.setLastDonationDate(input.donationDateElsewhere());
                donor.setAvailability(DonorAvailability.RECENTLY_DONATED);
            } else {
                donor.setAvailability(DonorAvailability.UNAVAILABLE);
            }
        }
        DonorRequestReply reply = replies.save(new DonorRequestReply(request, donor, input.accepted(), reason, other,
                input.donationDateElsewhere()));
        replies.flush();
        donors.save(donor);
        if (input.accepted() && unitsStillNeededBeforeReply > 0 && progress.unitsStillNeeded(request) == 0) {
            notifications.progressChanged(request,
                    "Matching donors have committed all currently needed units. Staff will confirm donations and update your request.");
        }
        return reply;
    }
}
