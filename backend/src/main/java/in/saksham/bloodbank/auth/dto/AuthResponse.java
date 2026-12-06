package in.saksham.bloodbank.auth.dto;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        String accountType,
        String email,
        boolean adminManager) {
}
