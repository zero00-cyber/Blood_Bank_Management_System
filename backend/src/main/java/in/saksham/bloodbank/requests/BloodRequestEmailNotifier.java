package in.saksham.bloodbank.requests;

import in.saksham.bloodbank.domain.AccountRole;
import in.saksham.bloodbank.repository.AccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class BloodRequestEmailNotifier {
    private static final Logger log = LoggerFactory.getLogger(BloodRequestEmailNotifier.class);

    private final JavaMailSender mailSender;
    private final AccountRepository accounts;
    private final boolean enabled;
    private final String fromAddress;

    public BloodRequestEmailNotifier(JavaMailSender mailSender,
                                     AccountRepository accounts,
                                     @Value("${app.notifications.email-enabled:false}") boolean enabled,
                                     @Value("${app.notifications.from:}") String fromAddress) {
        this.mailSender = mailSender;
        this.accounts = accounts;
        this.enabled = enabled;
        this.fromAddress = fromAddress == null ? "" : fromAddress.trim();
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Async
    public void onRequestEvent(BloodRequestNotificationEvent event) {
        if (!enabled || fromAddress.isBlank()) {
            log.info("Email notification skipped for request {} because email is not configured.", event.requestId());
            return;
        }

        send(event.requesterEmail(), requesterSubject(event), requesterBody(event), event.requestId());
        if (event.newlySubmitted()) {
            accounts.findByRoleAndEnabledTrue(AccountRole.ADMIN).stream()
                    .map(account -> account.getEmail())
                    .filter(email -> email != null && !email.isBlank())
                    .distinct()
                    .forEach(email -> send(email, "New blood request #" + event.requestId(), adminBody(event), event.requestId()));
        }
    }

    private void send(String recipient, String subject, String body, Long requestId) {
        if (recipient == null || recipient.isBlank()) return;
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(body);
        try {
            mailSender.send(message);
            log.info("Sent request email notification for request {}.", requestId);
        } catch (MailException exception) {
            log.warn("Could not send request email notification for request {} ({}).",
                    requestId, exception.getClass().getSimpleName());
        }
    }

    private String requesterSubject(BloodRequestNotificationEvent event) {
        return event.newlySubmitted()
                ? "We received your blood request #" + event.requestId()
                : event.progressMessage() != null
                    ? "Progress on blood request #" + event.requestId()
                : "Blood request #" + event.requestId() + " status update";
    }

    private String requesterBody(BloodRequestNotificationEvent event) {
        String greeting = event.requesterName() == null || event.requesterName().isBlank()
                ? "Hello," : "Hello " + event.requesterName() + ",";
        if (event.newlySubmitted()) {
            return greeting + "\n\nWe received your blood request.\n"
                    + requestSummary(event) + "\nStatus: " + event.status()
                    + "\n\nBlood-bank staff will review the request and the uploaded hospital document. We will email you when its status changes.";
        }
        if (event.progressMessage() != null && !event.progressMessage().isBlank()) {
            return greeting + "\n\n" + event.progressMessage() + "\n"
                    + requestSummary(event) + "\nCurrent status: " + event.status()
                    + "\n\nPlease check Saksham for current progress. Staff confirm donation outcomes and request completion.";
        }
        return greeting + "\n\nThe status of your blood request has changed.\n"
                + requestSummary(event) + "\nNew status: " + event.status()
                + "\n\nPlease contact the blood bank if you need more information.";
    }

    private String adminBody(BloodRequestNotificationEvent event) {
        return "A new blood request needs staff review.\n\n"
                + requestSummary(event)
                + "\nRequester: " + event.requesterName()
                + "\nRequester email: " + event.requesterEmail()
                + "\nReview the request and its uploaded authorization document in the admin dashboard.";
    }

    private String requestSummary(BloodRequestNotificationEvent event) {
        return "Request #: " + event.requestId()
                + "\nComponent: " + event.component()
                + "\nBlood group: " + event.bloodGroup()
                + "\nUnits: " + event.unitsRequested()
                + "\nHospital: " + event.hospitalName();
    }
}
