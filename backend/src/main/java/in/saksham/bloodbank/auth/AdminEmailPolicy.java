package in.saksham.bloodbank.auth;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AdminEmailPolicy {
    private final String domain;

    public AdminEmailPolicy(@Value("${app.security.admin-email-domain:saksham.ac.in}") String domain) {
        this.domain = domain.trim().toLowerCase(Locale.ROOT).replaceFirst("^@", "");
    }

    public boolean allows(String email) {
        return email != null && email.trim().toLowerCase(Locale.ROOT).endsWith("@" + domain);
    }
}
