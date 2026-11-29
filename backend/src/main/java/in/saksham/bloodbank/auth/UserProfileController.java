package in.saksham.bloodbank.auth;

import in.saksham.bloodbank.domain.UserProfile;
import in.saksham.bloodbank.repository.UserProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/user/profile")
public class UserProfileController {
    private final UserProfileRepository profiles;

    public UserProfileController(UserProfileRepository profiles) {
        this.profiles = profiles;
    }

    @GetMapping
    public UserDetailsResponse me(@AuthenticationPrincipal Jwt jwt) {
        Long accountId = ((Number) jwt.getClaim("accountId")).longValue();
        UserProfile profile = profiles.findByAccountId(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User profile was not found."));
        return new UserDetailsResponse(profile.getFullName(), profile.getAccount().getEmail(),
                profile.getPhone(), profile.getUserType().name(), profile.getGender() == null ? null : profile.getGender().name());
    }

    public record UserDetailsResponse(String fullName, String email, String phone, String userType, String gender) { }
}
