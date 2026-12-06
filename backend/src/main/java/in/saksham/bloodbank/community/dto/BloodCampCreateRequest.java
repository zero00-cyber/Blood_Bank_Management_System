package in.saksham.bloodbank.community.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BloodCampCreateRequest(
        @NotBlank @Size(max = 140) String name,
        @NotBlank @Size(max = 300) String address,
        @NotNull @FutureOrPresent LocalDate date,
        @NotNull LocalTime time) { }
