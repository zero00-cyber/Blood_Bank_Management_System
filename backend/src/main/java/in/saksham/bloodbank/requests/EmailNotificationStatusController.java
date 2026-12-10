package in.saksham.bloodbank.requests;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/notifications")
public class EmailNotificationStatusController {
    private final boolean enabled;
    private final boolean senderConfigured;
    private final boolean smtpCredentialsConfigured;

    public EmailNotificationStatusController(
            @Value("${app.notifications.email-enabled:false}") boolean enabled,
            @Value("${app.notifications.from:}") String from,
            @Value("${spring.mail.username:}") String username,
            @Value("${spring.mail.password:}") String password) {
        this.enabled = enabled;
        this.senderConfigured = from != null && !from.isBlank();
        this.smtpCredentialsConfigured = username != null && !username.isBlank()
                && password != null && !password.isBlank();
    }

    @GetMapping("/email-status")
    public EmailStatus emailStatus() {
        boolean ready = enabled && senderConfigured && smtpCredentialsConfigured;
        String message = ready
                ? "Email notifications are enabled. Delivery still depends on the SMTP provider accepting each message."
                : "Email is not ready. Set EMAIL_NOTIFICATIONS_ENABLED=true, SMTP_USERNAME, SMTP_PASSWORD, and EMAIL_FROM in the active environment. For Render, use the service Environment settings; for local runs, use local-secrets.properties. Then redeploy or restart Spring Boot.";
        return new EmailStatus(ready, message);
    }

    public record EmailStatus(boolean ready, String message) { }
}
