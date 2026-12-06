package in.saksham.bloodbank.auth;

import java.util.List;

import in.saksham.bloodbank.auth.dto.AdminEmployeeCreateRequest;
import in.saksham.bloodbank.auth.dto.AdminEmployeeAccessRequest;
import in.saksham.bloodbank.auth.dto.AdminEmployeeResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/employees")
public class AdminEmployeeController {
    private final AdminEmployeeService employees;

    public AdminEmployeeController(AdminEmployeeService employees) { this.employees = employees; }

    @GetMapping
    public List<AdminEmployeeResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return employees.list(((Number) jwt.getClaim("accountId")).longValue());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminEmployeeResponse create(@AuthenticationPrincipal Jwt jwt,
                                        @Valid @RequestBody AdminEmployeeCreateRequest input) {
        return employees.create(((Number) jwt.getClaim("accountId")).longValue(), input);
    }

    @PostMapping("/{employeeId}/disable")
    public AdminEmployeeResponse disable(@AuthenticationPrincipal Jwt jwt,
                                         @PathVariable Long employeeId,
                                         @Valid @RequestBody AdminEmployeeAccessRequest input) {
        return employees.disable(((Number) jwt.getClaim("accountId")).longValue(), employeeId, input);
    }
}
