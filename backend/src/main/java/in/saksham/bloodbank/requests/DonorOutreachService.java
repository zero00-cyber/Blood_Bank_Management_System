package in.saksham.bloodbank.requests;

import java.util.List;
import java.time.LocalDate;

import in.saksham.bloodbank.domain.DonorOutreach;
import in.saksham.bloodbank.domain.DonorProfile;
import in.saksham.bloodbank.repository.BloodRequestRepository;
import in.saksham.bloodbank.repository.DonorOutreachRepository;
import in.saksham.bloodbank.repository.DonorProfileRepository;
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
    public DonorOutreachService(BloodRequestRepository requests, DonorProfileRepository donors,
                                DonorOutreachRepository outreach, InventoryService inventory) {
        this.requests = requests; this.donors = donors; this.outreach = outreach; this.inventory = inventory;
    }

    @Transactional
    public DonorOutreachResponse record(Long requestId, DonorOutreachCreateRequest input) {
        var request = requests.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blood request was not found."));
        if (inventory.availableUnits(request.getBloodGroup(), request.getComponent()) >= request.getUnitsRequested()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Inventory covers this request; donor outreach is not needed.");
        }
        if (request.getComponent() != BloodComponent.WHOLE_BLOOD) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Donor outreach is supported only for whole blood requests.");
        }
        DonorProfile donor = donors.findById(input.donorProfileId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Donor profile was not found."));
        if (donor.getBloodGroup() != request.getBloodGroup()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The donor blood group does not match the request.");
        }
        if (input.donationCompleted() && (!input.contacted() || !input.screened())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Record donor contact and screening before confirming a donation.");
        }
        if (input.donationCompleted() && outreach.existsByBloodRequest_IdAndDonor_IdAndDonationCompletedTrue(requestId, donor.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This donor's completed donation is already recorded for this request.");
        }
        DonorOutreach saved = outreach.save(new DonorOutreach(request, donor, input.contacted(), input.screened(),
                input.donationCompleted(), input.notes() == null ? null : input.notes().trim()));
        if (input.donationCompleted()) {
            donor.setLastDonationDate(LocalDate.now());
            donor.setAvailability(in.saksham.bloodbank.domain.DonorAvailability.RECENTLY_DONATED);
            donor.setBankDonationCount(donor.getBankDonationCount() + 1);
            donors.save(donor);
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
}
