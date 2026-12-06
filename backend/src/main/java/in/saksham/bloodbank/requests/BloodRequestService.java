package in.saksham.bloodbank.requests;

import java.util.List;

import in.saksham.bloodbank.domain.AccountRole;
import in.saksham.bloodbank.domain.BloodRequest;
import in.saksham.bloodbank.domain.BloodComponent;
import in.saksham.bloodbank.domain.RequestStatus;
import in.saksham.bloodbank.domain.UserProfile;
import in.saksham.bloodbank.repository.AccountRepository;
import in.saksham.bloodbank.repository.BloodRequestRepository;
import in.saksham.bloodbank.repository.UserProfileRepository;
import in.saksham.bloodbank.repository.RequestDocumentRepository;
import in.saksham.bloodbank.domain.DocumentReviewStatus;
import in.saksham.bloodbank.inventory.InventoryService;
import in.saksham.bloodbank.requests.dto.AdminBloodRequestResponse;
import in.saksham.bloodbank.requests.dto.BloodRequestCreateRequest;
import in.saksham.bloodbank.requests.dto.BloodRequestResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BloodRequestService {
    private final AccountRepository accounts;
    private final UserProfileRepository profiles;
    private final BloodRequestRepository requests;
    private final RequestDocumentRepository documents;
    private final InventoryService inventory;
    private final DonorRequestProgressService progress;
    private final BloodRequestNotificationPublisher notifications;

    public BloodRequestService(AccountRepository accounts, UserProfileRepository profiles, BloodRequestRepository requests,
                               RequestDocumentRepository documents,
                               InventoryService inventory, DonorRequestProgressService progress,
                               BloodRequestNotificationPublisher notifications) {
        this.accounts = accounts;
        this.profiles = profiles;
        this.requests = requests;
        this.documents = documents;
        this.inventory = inventory;
        this.progress = progress;
        this.notifications = notifications;
    }

    @Transactional
    public BloodRequestResponse create(Long accountId, BloodRequestCreateRequest input) {
        int available = inventory.availableUnits(input.bloodGroup(), input.component());
        if (available == 0 && !inventory.hasPotentialDonor(input.bloodGroup(), input.component())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This blood type is not currently available in inventory and there are no potential donors to contact.");
        }
        UserProfile requester = profiles.findByAccountId(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User profile was not found."));
        BloodRequest request = new BloodRequest(requester, input.bloodGroup(), input.component(), input.unitsRequested(),
                input.hospitalName().trim(), "");
        BloodRequest saved = requests.save(request);
        publishEmailEvent(saved, true);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<BloodRequestResponse> mine(Long accountId) {
        UserProfile requester = profiles.findByAccountId(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User profile was not found."));
        return requests.findByRequesterIdOrderByCreatedAtDesc(requester.getId()).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AdminBloodRequestResponse> allForAdmin() {
        return requests.findAll().stream().map(this::toAdminResponse).toList();
    }

    @Transactional
    public void reconcileApprovedAllocations() {
        for (BloodRequest approved : requests.findByStatusOrderByCreatedAtAsc(RequestStatus.APPROVED)) {
            BloodRequest locked = requests.findByIdForUpdate(approved.getId()).orElse(null);
            if (locked == null || locked.getStatus() != RequestStatus.APPROVED) continue;
            int outstanding = locked.getUnitsRequested() - locked.getUnitsAllocated();
            if (outstanding <= 0) continue;
            int deducted = inventory.deductAvailableUnits(locked.getBloodGroup(), locked.getComponent(), outstanding);
            locked.addUnitsAllocated(deducted);
        }
    }

    @Transactional
    public AdminBloodRequestResponse updateStatus(Long requestId, RequestStatus next) {
        BloodRequest request = requests.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blood request was not found."));
        if (!RequestStatusPolicy.canTransition(request.getStatus(), next)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Request status cannot move from " + request.getStatus() + " to " + next + ".");
        }
        if (next == RequestStatus.APPROVED
                && !documents.existsByBloodRequest_IdAndReviewStatus(request.getId(), DocumentReviewStatus.ACCEPTED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot approve this request: no authorization document has been accepted. Review and accept an uploaded document first.");
        }
        if (next == RequestStatus.APPROVED && progress.unitsStillNeeded(request) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This request still needs " + progress.unitsStillNeeded(request)
                            + " unit(s) from inventory or accepted donor commitments before it can be approved.");
        }
        if (next == RequestStatus.FULFILLED && request.getUnitsAllocated() < request.getUnitsRequested()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The request cannot be marked fulfilled until inventory covers all requested units.");
        }
        boolean changed = request.getStatus() != next;
        if (changed && next == RequestStatus.APPROVED) {
            int stillToAllocate = request.getUnitsRequested() - request.getUnitsAllocated();
            request.addUnitsAllocated(inventory.deductAvailableUnits(request.getBloodGroup(), request.getComponent(), stillToAllocate));
        }
        request.setStatus(next);
        if (changed) publishEmailEvent(request, false);
        return toAdminResponse(request);
    }

    @Transactional(readOnly = true)
    public BloodRequest requireOwnedRequest(Long requestId, Long accountId) {
        accounts.findById(accountId).filter(a -> a.getRole() == AccountRole.USER && a.isEnabled())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User account was not found."));
        return requests.findByIdAndRequester_Account_Id(requestId, accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blood request was not found."));
    }

    private BloodRequestResponse toResponse(BloodRequest r) {
        return new BloodRequestResponse(r.getId(), r.getBloodGroup(), r.getComponent(), r.getUnitsRequested(), r.getHospitalName(),
                r.getHospitalAddress(), r.getStatus(), r.getCreatedAt(), inventory.availableUnits(r.getBloodGroup(), r.getComponent()),
                progress.unitsCommitted(r.getId()), progress.unitsStillNeeded(r), r.getUnitsAllocated());
    }

    private AdminBloodRequestResponse toAdminResponse(BloodRequest r) {
        UserProfile p = r.getRequester();
        return new AdminBloodRequestResponse(r.getId(), p.getFullName(), p.getAccount().getEmail(), p.getPhone(),
                r.getBloodGroup(), r.getComponent(), r.getUnitsRequested(), r.getHospitalName(), r.getHospitalAddress(),
                r.getStatus(), r.getCreatedAt(), inventory.availableUnits(r.getBloodGroup(), r.getComponent()),
                progress.unitsCommitted(r.getId()), progress.unitsStillNeeded(r), r.getUnitsAllocated());
    }

    private void publishEmailEvent(BloodRequest request, boolean newlySubmitted) {
        notifications.statusChanged(request, newlySubmitted);
    }
}
