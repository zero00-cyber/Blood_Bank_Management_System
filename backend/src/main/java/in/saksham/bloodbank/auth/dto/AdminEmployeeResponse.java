package in.saksham.bloodbank.auth.dto;

public record AdminEmployeeResponse(Long id, String email, boolean primaryAdmin, boolean enabled) { }
