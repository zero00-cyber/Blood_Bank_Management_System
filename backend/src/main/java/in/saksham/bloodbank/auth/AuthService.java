package in.saksham.bloodbank.auth;

import in.saksham.bloodbank.auth.dto.AuthResponse;
import in.saksham.bloodbank.auth.dto.LoginRequest;
import in.saksham.bloodbank.auth.dto.RegisterUserRequest;
import in.saksham.bloodbank.domain.Account;
import in.saksham.bloodbank.domain.AccountRole;
import in.saksham.bloodbank.domain.DonorProfile;
import in.saksham.bloodbank.domain.UserProfile;
import in.saksham.bloodbank.domain.UserType;
import in.saksham.bloodbank.repository.AccountRepository;
import in.saksham.bloodbank.repository.DonorProfileRepository;
import in.saksham.bloodbank.repository.UserProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final AccountRepository accountRepository;
    private final UserProfileRepository userProfileRepository;
    private final DonorProfileRepository donorProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthService(AccountRepository accountRepository,
                       UserProfileRepository userProfileRepository,
                       DonorProfileRepository donorProfileRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenService jwtTokenService) {
        this.accountRepository = accountRepository;
        this.userProfileRepository = userProfileRepository;
        this.donorProfileRepository = donorProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    @Transactional
    public AuthResponse registerUser(RegisterUserRequest request) {
        String email = normalizeEmail(request.email());
        if (accountRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        boolean donor = request.userType() == UserType.DONOR || request.userType() == UserType.BOTH;
        if (donor && request.bloodGroup() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Blood group is required for a donor profile.");
        }

        Account account = accountRepository.save(new Account(
                email, passwordEncoder.encode(request.password()), AccountRole.USER));
        UserProfile profile = userProfileRepository.save(new UserProfile(
                account, request.fullName().trim(), request.phone().trim(), request.userType(), request.gender()));
        if (donor) {
            donorProfileRepository.save(new DonorProfile(profile, request.bloodGroup()));
        }
        return createResponse(account);
    }

    @Transactional(readOnly = true)
    public AuthResponse loginUser(LoginRequest request) {
        return authenticate(request, AccountRole.USER);
    }

    @Transactional(readOnly = true)
    public AuthResponse loginAdmin(LoginRequest request) {
        return authenticate(request, AccountRole.ADMIN);
    }

    private AuthResponse authenticate(LoginRequest request, AccountRole expectedRole) {
        String email = normalizeEmail(request.email());
        Account account = accountRepository.findByEmailIgnoreCase(email)
                .filter(Account::isEnabled)
                .filter(candidate -> candidate.getRole() == expectedRole)
                .filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect."));
        return createResponse(account);
    }

    private AuthResponse createResponse(Account account) {
        JwtTokenService.TokenDetails token = jwtTokenService.createToken(account);
        long expiresIn = Math.max(0, token.expiresAt().getEpochSecond() - java.time.Instant.now().getEpochSecond());
        return new AuthResponse(token.value(), "Bearer", expiresIn, account.getRole().name(), account.getEmail());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
