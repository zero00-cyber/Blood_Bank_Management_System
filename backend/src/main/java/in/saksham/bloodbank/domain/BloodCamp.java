package in.saksham.bloodbank.domain;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "blood_camps")
public class BloodCamp extends BaseEntity {
    @NotBlank
    @Size(max = 140)
    @Column(name = "camp_name", nullable = false, length = 140)
    private String name;

    @NotBlank
    @Size(max = 300)
    @Column(nullable = false, length = 300)
    private String address;

    @NotNull
    @FutureOrPresent
    @Column(name = "camp_date", nullable = false)
    private LocalDate date;

    @NotNull
    @Column(name = "camp_time", nullable = false)
    private LocalTime time;

    protected BloodCamp() { }

    public BloodCamp(String name, String address, LocalDate date, LocalTime time) {
        this.name = name;
        this.address = address;
        this.date = date;
        this.time = time;
    }

    public String getName() { return name; }
    public String getAddress() { return address; }
    public LocalDate getDate() { return date; }
    public LocalTime getTime() { return time; }
}
