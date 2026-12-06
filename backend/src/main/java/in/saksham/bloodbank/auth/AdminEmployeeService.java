package in.saksham.bloodbank.auth;

import java.util.List;
import java.util.Locale;

import in.saksham.bloodbank.auth.dto.AdminEmployeeCreateRequest;
import in.saksham.bloodbank.auth.dto.AdminEmployeeResponse;
import in.saksham.bloodbank.auth.dto.AdminEmployeeAccessRequest;
import in.saksham.bloodbank.domain.Account;
import in.saksham.bloodbank.domain.AccountRole;
import in.saksham.bloodbank.repository.AccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminEmployeeService {
    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final AdminEmailPolicy adminEmailPolicy;

    public AdminEmployeeService(AccountRepository accounts, PasswordEncoder passwords, AdminEmailPolicy adminEmailPolicy) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.adminEmailPolicy = adminEmailPolicy;
    }

    @Transactional(readOnly = true)
    public List<AdminEmployeeResponse> list(Long creatorId) {
        requirePrimaryAdmin(creatorId);
        return accounts.findByRoleAndEnabledTrue(AccountRole.ADMIN).stream().map(this::toResponse).toList();
    }

    @Transactional
    public AdminEmployeeResponse create(Long creatorId, AdminEmployeeCreateRequest input) {
        Account creator = requirePrimaryAdmin(creatorId);
        if (!passwords.matches(input.primaryAdminPassword(), creator.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Primary administrator password is incorrect.");
        }
        String email = input.email().trim().toLowerCase(Locale.ROOT);
        if (!adminEmailPolicy.allows(email)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employee emails must use the @saksham.ac.in domain.");
        }
        if (accounts.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        Account employee = new Account(email, passwords.encode(input.password()), AccountRole.ADMIN);
        return toResponse(accounts.save(employee));
    }

    @Transactional
    public AdminEmployeeResponse disable(Long creatorId, Long employeeId, AdminEmployeeAccessRequest input) {
        Account creator = requirePrimaryAdmin(creatorId);
        if (!passwords.matches(input.primaryAdminPassword(), creator.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Primary administrator password is incorrect.");
        }
        Account employee = accounts.findById(employeeId)
                .filter(account -> account.getRole() == AccountRole.ADMIN)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee administrator was not found."));
        if (employee.isAdminManager()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "The primary administrator cannot be removed here.");
        }
        employee.setEnabled(false);
        employee.setAdminManager(false);
        return toResponse(accounts.save(employee));
    }

    private AdminEmployeeResponse toResponse(Account account) {
        return new AdminEmployeeResponse(account.getId(), account.getEmail(), account.isAdminManager(), account.isEnabled());
    }

    private Account requirePrimaryAdmin(Long creatorId) {
        return accounts.findById(creatorId)
                .filter(Account::isEnabled)
                .filter(account -> account.getRole() == AccountRole.ADMIN && account.isAdminManager())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Only the primary administrator can manage employees."));
    }
}
