package in.saksham.bloodbank.auth;

import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthCheckController {

    @GetMapping("/api/user/session")
    public Map<String, String> userSession(Authentication authentication) {
        return sessionDetails(authentication);
    }

    @GetMapping("/api/admin/session")
    public Map<String, String> adminSession(Authentication authentication) {
        return sessionDetails(authentication);
    }

    private Map<String, String> sessionDetails(Authentication authentication) {
        JwtAuthenticationToken token = (JwtAuthenticationToken) authentication;
        return Map.of("email", token.getToken().getSubject(),
                "role", token.getToken().getClaimAsString("role"));
    }
}
