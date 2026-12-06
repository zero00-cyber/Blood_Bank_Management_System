package in.saksham.bloodbank.auth;

import java.time.LocalDateTime;
import java.util.List;

import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.BloodComponent;
import in.saksham.bloodbank.domain.DonorRequestReply;
import in.saksham.bloodbank.domain.DonorProfile;
import in.saksham.bloodbank.domain.DonorAvailability;
import in.saksham.bloodbank.domain.RequestStatus;
import in.saksham.bloodbank.domain.UserProfile;
import in.saksham.bloodbank.inventory.InventoryService;
import in.saksham.bloodbank.requests.DonorRequestProgressService;
import in.saksham.bloodbank.repository.BloodRequestRepository;
import in.saksham.bloodbank.repository.DonorOutreachRepository;
import in.saksham.bloodbank.repository.DonorRequestReplyRepository;
import in.saksham.bloodbank.repository.DonorProfileRepository;
import in.saksham.bloodbank.repository.UserProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/user/dashboard")
public class UserDashboardController {
    private final UserProfileRepository profiles;
    private final DonorProfileRepository donors;
    private final DonorOutreachRepository outreach;
    private final BloodRequestRepository requests;
    private final DonorRequestReplyRepository replies;
    private final InventoryService inventory;
    private final DonorRequestProgressService progress;

    public UserDashboardController(UserProfileRepository profiles, DonorProfileRepository donors,
                                   DonorOutreachRepository outreach, BloodRequestRepository requests,
                                   DonorRequestReplyRepository replies, InventoryService inventory,
                                   DonorRequestProgressService progress) {
        this.profiles = profiles;
        this.donors = donors;
        this.outreach = outreach;
        this.requests = requests;
        this.replies = replies;
        this.inventory = inventory;
        this.progress = progress;
    }

    @GetMapping
    public DashboardResponse dashboard(@AuthenticationPrincipal Jwt jwt) {
        Long accountId = ((Number) jwt.getClaim("accountId")).longValue();
        UserProfile profile = profiles.findByAccountId(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User profile was not found."));
        DonorProfile donor = donors.findByUserProfileId(profile.getId()).orElse(null);
        if (donor == null) {
            return new DashboardResponse(profile.getFullName(), profile.getAccount().getEmail(), profile.getPhone(),
                    profile.getUserType().name(), profile.getGender() == null ? null : profile.getGender().name(),
                    null, null, 0, null, List.of());
        }

        List<MatchNotice> matches = donor.getAvailability() == DonorAvailability.AVAILABLE ? requests
                .findByBloodGroupAndStatusInOrderByCreatedAtDesc(donor.getBloodGroup(),
                        List.of(RequestStatus.SUBMITTED, RequestStatus.UNDER_REVIEW, RequestStatus.APPROVED))
                .stream().filter(row -> row.getComponent() == BloodComponent.WHOLE_BLOOD)
                .filter(row -> progress.unitsStillNeeded(row) > 0)
                .limit(10)
                .map(row -> {
                    var reply = replies.findByBloodRequestIdAndDonorProfileId(row.getId(), donor.getId());
                    return new MatchNotice(row.getId(), row.getBloodGroup(), row.getComponent(), row.getUnitsRequested(),
                            inventory.availableUnits(row.getBloodGroup(), row.getComponent()),
                            progress.unitsCommitted(row.getId()), progress.unitsStillNeeded(row),
                            row.getHospitalName(), row.getStatus().name(), row.getCreatedAt(), reply.isPresent(),
                            reply.map(DonorRequestReply::isAccepted).orElse(null),
                            reply.map(item -> item.getReason() == null ? null : item.getReason().name()).orElse(null));
                })
                .toList() : List.of();
        return new DashboardResponse(profile.getFullName(), profile.getAccount().getEmail(), profile.getPhone(),
                profile.getUserType().name(), profile.getGender() == null ? null : profile.getGender().name(),
                donor.getBloodGroup(), donor.getAvailability().name(),
                Math.max((long) donor.getBankDonationCount(), outreach.countByDonor_IdAndDonationCompletedTrue(donor.getId())),
                donor.getLastDonationDate(), matches);
    }

    public record DashboardResponse(String fullName, String email, String phone, String userType, String gender,
                                    BloodGroup bloodGroup, String availability, long donationCount,
                                    java.time.LocalDate lastDonationDate, List<MatchNotice> matchingRequests) { }

    public record MatchNotice(Long requestId, BloodGroup bloodGroup, BloodComponent component, int unitsRequested,
                              int unitsAvailable, int donorUnitsCommitted, int donorUnitsRemaining,
                              String hospitalName, String status, LocalDateTime createdAt, boolean replied,
                              Boolean accepted, String responseReason) { }
}
