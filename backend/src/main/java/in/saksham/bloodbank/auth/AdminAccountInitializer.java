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
    private final AdminEmailPolicy adminEmailPolicy;

    public AdminAccountInitializer(AccountRepository accountRepository,
                                   PasswordEncoder passwordEncoder,
                                   @Value("${app.admin.initial-email:}") String initialEmail,
                                   @Value("${app.admin.initial-password:}") String initialPassword,
                                   AdminEmailPolicy adminEmailPolicy) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.initialEmail = initialEmail;
        this.initialPassword = initialPassword;
        this.adminEmailPolicy = adminEmailPolicy;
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
        if (!adminEmailPolicy.allows(email)) {
            throw new IllegalStateException("The primary admin email must use the @saksham.ac.in domain.");
        }
        for (Account admin : accountRepository.findByRoleAndEnabledTrue(AccountRole.ADMIN)) {
            if (!adminEmailPolicy.allows(admin.getEmail())
                    || (admin.isAdminManager() && !admin.getEmail().equalsIgnoreCase(email))) {
                admin.setEnabled(false);
                admin.setAdminManager(false);
                accountRepository.save(admin);
            } else if (admin.isAdminManager() && !admin.getEmail().equalsIgnoreCase(email)) {
                admin.setEnabled(false);
                admin.setAdminManager(false);
                accountRepository.save(admin);
            }
        }
        var existing = accountRepository.findByEmailIgnoreCase(email);
        if (existing.isPresent()) {
            if (existing.get().getRole() != AccountRole.ADMIN) {
                throw new IllegalStateException("The configured initial admin email is already assigned to a user account.");
            }
            if (!existing.get().isAdminManager()) {
                existing.get().setAdminManager(true);
                accountRepository.save(existing.get());
            }
            return;
        }

        Account admin = new Account(email, passwordEncoder.encode(initialPassword), AccountRole.ADMIN);
        admin.setAdminManager(true);
        accountRepository.save(admin);
    }
}
