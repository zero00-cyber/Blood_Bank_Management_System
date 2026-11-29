package in.saksham.bloodbank.auth.dto;

import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.UserType;
import in.saksham.bloodbank.domain.Gender;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterUserRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Pattern(regexp = "^[0-9+() .-]{7,20}$") String phone,
        @NotNull UserType userType,
        BloodGroup bloodGroup,
        Gender gender) {
}
