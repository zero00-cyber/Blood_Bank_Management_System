package in.saksham.bloodbank.donor;

import in.saksham.bloodbank.donor.dto.DonorProfileResponse;
import in.saksham.bloodbank.donor.dto.DonorProfileUpdateRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user/donor-profile")
public class DonorProfileController {

    private final DonorService donorService;

    public DonorProfileController(DonorService donorService) {
        this.donorService = donorService;
    }

    @GetMapping
    public DonorProfileResponse getMyProfile(@AuthenticationPrincipal Jwt jwt) {
        return donorService.getMyProfile(accountId(jwt));
    }

    @PutMapping
    public DonorProfileResponse updateMyProfile(@AuthenticationPrincipal Jwt jwt,
                                                @Valid @RequestBody DonorProfileUpdateRequest request) {
        return donorService.updateMyProfile(accountId(jwt), request);
    }

    private Long accountId(Jwt jwt) {
        return ((Number) jwt.getClaim("accountId")).longValue();
    }
}
