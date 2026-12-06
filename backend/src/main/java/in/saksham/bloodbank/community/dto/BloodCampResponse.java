package in.saksham.bloodbank.community.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record BloodCampResponse(Long id, String name, String address, LocalDate date, LocalTime time, String message) { }
