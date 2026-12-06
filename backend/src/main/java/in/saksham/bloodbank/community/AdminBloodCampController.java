package in.saksham.bloodbank.community;

import java.util.List;

import in.saksham.bloodbank.community.dto.BloodCampCreateRequest;
import in.saksham.bloodbank.community.dto.BloodCampResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/camps")
public class AdminBloodCampController {
    private final BloodCampService camps;

    public AdminBloodCampController(BloodCampService camps) { this.camps = camps; }

    @GetMapping
    public List<BloodCampResponse> all() { return camps.all(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BloodCampResponse create(@Valid @RequestBody BloodCampCreateRequest input) { return camps.create(input); }
}
