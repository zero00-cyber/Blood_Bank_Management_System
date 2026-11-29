package in.saksham.bloodbank.auth;

import in.saksham.bloodbank.domain.Account;
import in.saksham.bloodbank.domain.AccountRole;
import in.saksham.bloodbank.repository.AccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminAccountInitializer implements ApplicationRunner {

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final String initialEmail;
    private final String initialPassword;

    public AdminAccountInitializer(AccountRepository accountRepository,
                                   PasswordEncoder passwordEncoder,
                                   @Value("${app.admin.initial-email:}") String initialEmail,
                                   @Value("${app.admin.initial-password:}") String initialPassword) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.initialEmail = initialEmail;
        this.initialPassword = initialPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (initialEmail.isBlank() && initialPassword.isBlank()) {
            return;
        }
        if (initialEmail.isBlank() || initialPassword.length() < 12) {
            throw new IllegalStateException("Set both app.admin.initial-email and an admin password of at least 12 characters.");
        }

        String email = initialEmail.trim().toLowerCase(java.util.Locale.ROOT);
        var existing = accountRepository.findByEmailIgnoreCase(email);
        if (existing.isPresent()) {
            if (existing.get().getRole() != AccountRole.ADMIN) {
                throw new IllegalStateException("The configured initial admin email is already assigned to a user account.");
            }
            return;
        }

        accountRepository.save(new Account(email, passwordEncoder.encode(initialPassword), AccountRole.ADMIN));
    }
}
