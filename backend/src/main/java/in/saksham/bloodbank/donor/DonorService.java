package in.saksham.bloodbank.donor;

import java.util.List;

import in.saksham.bloodbank.domain.AccountRole;
import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.DonorAvailability;
import in.saksham.bloodbank.domain.DonorProfile;
import in.saksham.bloodbank.domain.UserType;
import in.saksham.bloodbank.donor.dto.AdminDonorResponse;
import in.saksham.bloodbank.donor.dto.DonorProfileResponse;
import in.saksham.bloodbank.donor.dto.DonorProfileUpdateRequest;
import in.saksham.bloodbank.repository.AccountRepository;
import in.saksham.bloodbank.repository.DonorProfileRepository;
import in.saksham.bloodbank.repository.UserProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DonorService {

    private final AccountRepository accountRepository;
    private final UserProfileRepository userProfileRepository;
    private final DonorProfileRepository donorProfileRepository;

    public DonorService(AccountRepository accountRepository,
                        UserProfileRepository userProfileRepository,
                        DonorProfileRepository donorProfileRepository) {
        this.accountRepository = accountRepository;
        this.userProfileRepository = userProfileRepository;
        this.donorProfileRepository = donorProfileRepository;
    }

    @Transactional(readOnly = true)
    public DonorProfileResponse getMyProfile(Long accountId) {
        DonorProfile donor = findMyDonorProfile(accountId);
        return toPrivateProfileResponse(donor);
    }

    @Transactional
    public DonorProfileResponse updateMyProfile(Long accountId, DonorProfileUpdateRequest request) {
        var account = accountRepository.findById(accountId)
                .filter(candidate -> candidate.getRole() == AccountRole.USER && candidate.isEnabled())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User account was not found."));
        var profile = userProfileRepository.findByAccountId(account.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User profile was not found."));

        DonorProfile donor = donorProfileRepository.findByUserProfileId(profile.getId()).orElse(null);
        if (donor == null) {
            donor = new DonorProfile(profile, request.bloodGroup());
        }

        donor.setBloodGroup(request.bloodGroup());
        donor.setAvailability(request.availability());
        donor.setLastDonationDate(request.lastDonationDate());
        if (profile.getUserType() == UserType.PATIENT) {
            profile.setUserType(UserType.BOTH);
        }
        if (request.gender() != null) profile.setGender(request.gender());
        return toPrivateProfileResponse(donorProfileRepository.save(donor));
    }

    @Transactional(readOnly = true)
    public List<AdminDonorResponse> findDonorsForAdmin(BloodGroup bloodGroup) {
        return donorProfileRepository.findByBloodGroupOrderByCreatedAtAsc(bloodGroup).stream()
                .map(this::toAdminResponse)
                .toList();
    }

    private DonorProfile findMyDonorProfile(Long accountId) {
        var profile = userProfileRepository.findByAccountId(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User profile was not found."));
        return donorProfileRepository.findByUserProfileId(profile.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Donor profile was not found."));
    }

    private DonorProfileResponse toPrivateProfileResponse(DonorProfile donor) {
        return new DonorProfileResponse(donor.getBloodGroup(), donor.getAvailability(), donor.getLastDonationDate(),
                donor.getBankDonationCount());
    }

    private AdminDonorResponse toAdminResponse(DonorProfile donor) {
        var profile = donor.getUserProfile();
        return new AdminDonorResponse(donor.getId(), profile.getFullName(), profile.getAccount().getEmail(),
                profile.getPhone(), donor.getBloodGroup(), donor.getAvailability(), donor.getLastDonationDate(),
                donor.getBankDonationCount());
    }
}
