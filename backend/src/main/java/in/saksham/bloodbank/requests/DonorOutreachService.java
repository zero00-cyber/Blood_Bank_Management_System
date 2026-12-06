package in.saksham.bloodbank.requests;

import java.util.List;
import java.time.LocalDate;

import in.saksham.bloodbank.domain.DonorOutreach;
import in.saksham.bloodbank.domain.DonorProfile;
import in.saksham.bloodbank.repository.BloodRequestRepository;
import in.saksham.bloodbank.repository.DonorOutreachRepository;
import in.saksham.bloodbank.repository.DonorProfileRepository;
import in.saksham.bloodbank.repository.DonorRequestReplyRepository;
import in.saksham.bloodbank.inventory.InventoryService;
import in.saksham.bloodbank.domain.BloodComponent;
import in.saksham.bloodbank.requests.dto.DonorOutreachCreateRequest;
import in.saksham.bloodbank.requests.dto.DonorOutreachResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DonorOutreachService {
    private final BloodRequestRepository requests;
    private final DonorProfileRepository donors;
    private final DonorOutreachRepository outreach;
    private final InventoryService inventory;
    private final DonorRequestReplyRepository replies;
    private final DonorRequestProgressService progress;
    private final BloodRequestNotificationPublisher notifications;
    public DonorOutreachService(BloodRequestRepository requests, DonorProfileRepository donors,
                                DonorOutreachRepository outreach, InventoryService inventory,
                                DonorRequestReplyRepository replies, DonorRequestProgressService progress,
                                BloodRequestNotificationPublisher notifications) {
        this.requests = requests; this.donors = donors; this.outreach = outreach; this.inventory = inventory;
        this.replies = replies; this.progress = progress; this.notifications = notifications;
    }

    @Transactional
    public DonorOutreachResponse record(Long requestId, DonorOutreachCreateRequest input) {
        var request = requests.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blood request was not found."));
        if (inventory.availableUnits(request.getBloodGroup(), request.getComponent()) >= request.getUnitsRequested()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Inventory covers this request; donor outreach is not needed.");
        }
        if (request.getComponent() != BloodComponent.WHOLE_BLOOD) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Donor outreach is supported only for whole blood requests.");
        }
        DonorProfile donor = donors.findByIdForUpdate(input.donorProfileId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Donor profile was not found."));
        if (donor.getBloodGroup() != request.getBloodGroup()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The donor blood group does not match the request.");
        }
        if (input.donationCompleted() && (!input.contacted() || !input.screened())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Record donor contact and screening before confirming a donation.");
        }
        if (input.donationCompleted() && input.unableToDonate()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose either donation completed or unable to donate.");
        }
        if (input.unableToDonate() && !input.contacted()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Record donor contact before marking them unable to donate.");
        }
        var pledge = replies.findByBloodRequestIdAndDonorProfileId(requestId, donor.getId())
                .filter(row -> row.isAccepted() && row.isPledgeActive())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "Only an active donor commitment can be confirmed or reopened."));
        if (input.donationCompleted() && outreach.existsByBloodRequest_IdAndDonor_IdAndDonationCompletedTrue(requestId, donor.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This donor's completed donation is already recorded for this request.");
        }
        DonorOutreach saved = outreach.save(new DonorOutreach(request, donor, input.contacted(), input.screened(),
                input.donationCompleted(), input.notes() == null ? null : input.notes().trim()));
        if (input.donationCompleted()) {
            pledge.setPledgeActive(false);
            replies.save(pledge);
            donor.setLastDonationDate(LocalDate.now());
            donor.setAvailability(in.saksham.bloodbank.domain.DonorAvailability.RECENTLY_DONATED);
            donor.setBankDonationCount(donor.getBankDonationCount() + 1);
            donors.save(donor);
            inventory.addReceivedUnits(request.getBloodGroup(), request.getComponent(), 1);
            if (request.getStatus() == in.saksham.bloodbank.domain.RequestStatus.APPROVED) {
                int stillToAllocate = request.getUnitsRequested() - request.getUnitsAllocated();
                request.addUnitsAllocated(inventory.deductAvailableUnits(request.getBloodGroup(), request.getComponent(), stillToAllocate));
                requests.save(request);
            }
            notifications.progressChanged(request,
                    "A donor completed a donation for your request. The blood bank is updating stock and completing the remaining steps.");
        } else if (input.unableToDonate()) {
            pledge.setPledgeActive(false);
            replies.save(pledge);
            donor.setAvailability(in.saksham.bloodbank.domain.DonorAvailability.UNAVAILABLE);
            donors.save(donor);
            int remaining = progress.unitsStillNeeded(request);
            notifications.progressChanged(request, remaining > 0
                    ? "A donor could not complete their donation. The request is open again for " + remaining + " unit(s)."
                    : "A donor follow-up changed. The blood bank will confirm whether more donors are still needed.");
        }
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DonorOutreachResponse> list(Long requestId) {
        if (!requests.existsById(requestId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Blood request was not found.");
        return outreach.findByBloodRequestIdOrderByCreatedAtDesc(requestId).stream().map(this::toResponse).toList();
    }

    private DonorOutreachResponse toResponse(DonorOutreach row) {
        var p = row.getDonor().getUserProfile();
        return new DonorOutreachResponse(row.getId(), row.getBloodRequest().getId(), row.getDonor().getId(),
                p.getFullName(), p.getAccount().getEmail(), p.getPhone(), row.getDonor().getBloodGroup(),
                row.isContacted(), row.isScreened(), row.isDonationCompleted(), row.getNotes(), row.getUpdatedAt());
    }

    @Transactional(readOnly = true)
    public List<ActiveDonorPledge> listActivePledges(Long requestId) {
        if (!requests.existsById(requestId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Blood request was not found.");
        return replies.findByBloodRequestIdAndAcceptedTrueAndPledgeActiveTrueOrderByCreatedAtAsc(requestId).stream()
                .map(reply -> {
                    var profile = reply.getDonorProfile().getUserProfile();
                    return new ActiveDonorPledge(reply.getId(), reply.getDonorProfile().getId(),
                            profile.getFullName(), profile.getPhone());
                }).toList();
    }

    public record ActiveDonorPledge(Long replyId, Long donorProfileId, String donorName, String donorPhone) { }
}
