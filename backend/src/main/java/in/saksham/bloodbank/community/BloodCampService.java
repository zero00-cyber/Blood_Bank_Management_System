package in.saksham.bloodbank.community;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import in.saksham.bloodbank.community.dto.BloodCampCreateRequest;
import in.saksham.bloodbank.community.dto.BloodCampResponse;
import in.saksham.bloodbank.domain.BloodCamp;
import in.saksham.bloodbank.repository.BloodCampRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BloodCampService {
    private final BloodCampRepository camps;

    public BloodCampService(BloodCampRepository camps) { this.camps = camps; }

    @Transactional
    public BloodCampResponse create(BloodCampCreateRequest input) {
        BloodCamp camp = camps.save(new BloodCamp(input.name().trim(), input.address().trim(), input.date(), input.time()));
        return toResponse(camp);
    }

    @Transactional(readOnly = true)
    public List<BloodCampResponse> all() {
        return camps.findAllByOrderByDateAscTimeAsc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<BloodCampResponse> upcoming() {
        return camps.findByDateGreaterThanEqualOrderByDateAscTimeAsc(LocalDate.now()).stream().map(this::toResponse).toList();
    }

    private BloodCampResponse toResponse(BloodCamp camp) {
        String date = camp.getDate().format(DateTimeFormatter.ofPattern("d MMMM yyyy"));
        String time = camp.getTime().format(DateTimeFormatter.ofPattern("h:mm a"));
        String message = "You're invited to " + camp.getName() + ", a Saksham community blood donation camp. Join us at "
                + camp.getAddress() + " on " + date + " at " + time
                + ". Give a little time, share a little hope, and be part of something meaningful.";
        return new BloodCampResponse(camp.getId(), camp.getName(), camp.getAddress(), camp.getDate(), camp.getTime(), message);
    }
}
