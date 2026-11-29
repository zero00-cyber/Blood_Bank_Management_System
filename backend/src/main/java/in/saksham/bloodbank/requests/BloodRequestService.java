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
    private final InventoryService inventory;

    public BloodRequestService(AccountRepository accounts, UserProfileRepository profiles, BloodRequestRepository requests,
                               InventoryService inventory) {
        this.accounts = accounts;
        this.profiles = profiles;
        this.requests = requests;
        this.inventory = inventory;
    }

    @Transactional
    public BloodRequestResponse create(Long accountId, BloodRequestCreateRequest input) {
        int available = inventory.availableUnits(input.bloodGroup(), input.component());
        if (available >= input.unitsRequested()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The selected component is currently in stock. Please contact the blood bank instead of submitting a request.");
        }
        UserProfile requester = profiles.findByAccountId(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User profile was not found."));
        BloodRequest request = new BloodRequest(requester, input.bloodGroup(), input.component(), input.unitsRequested(),
                input.hospitalName().trim(), "");
        return toResponse(requests.save(request));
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
    public AdminBloodRequestResponse updateStatus(Long requestId, RequestStatus next) {
        BloodRequest request = requests.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blood request was not found."));
        if (!RequestStatusPolicy.canTransition(request.getStatus(), next)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Request status cannot move from " + request.getStatus() + " to " + next + ".");
        }
        request.setStatus(next);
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
                r.getHospitalAddress(), r.getStatus(), r.getCreatedAt());
    }

    private AdminBloodRequestResponse toAdminResponse(BloodRequest r) {
        UserProfile p = r.getRequester();
        return new AdminBloodRequestResponse(r.getId(), p.getFullName(), p.getAccount().getEmail(), p.getPhone(),
                r.getBloodGroup(), r.getComponent(), r.getUnitsRequested(), r.getHospitalName(), r.getHospitalAddress(),
                r.getStatus(), r.getCreatedAt());
    }
}
