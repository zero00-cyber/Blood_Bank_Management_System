package in.saksham.bloodbank.community;

import java.util.List;

import in.saksham.bloodbank.community.dto.BloodCampResponse;
import in.saksham.bloodbank.community.dto.CommunityImpactResponse;
import in.saksham.bloodbank.domain.AccountRole;
import in.saksham.bloodbank.domain.RequestStatus;
import in.saksham.bloodbank.repository.AccountRepository;
import in.saksham.bloodbank.repository.BloodRequestRepository;
import in.saksham.bloodbank.repository.DonorProfileRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
public class PublicCommunityController {
    private final BloodCampService camps;
    private final DonorProfileRepository donors;
    private final BloodRequestRepository requests;
    private final AccountRepository accounts;

    public PublicCommunityController(BloodCampService camps, DonorProfileRepository donors,
                                     BloodRequestRepository requests, AccountRepository accounts) {
        this.camps = camps;
        this.donors = donors;
        this.requests = requests;
        this.accounts = accounts;
    }

    @GetMapping("/camps")
    public List<BloodCampResponse> camps() { return camps.upcoming(); }

    @GetMapping("/impact")
    public CommunityImpactResponse impact() {
        return new CommunityImpactResponse(donors.sumBankDonationCount(),
                requests.sumUnitsRequestedByStatus(RequestStatus.FULFILLED),
                accounts.countByRoleAndEnabledTrue(AccountRole.USER));
    }
}
