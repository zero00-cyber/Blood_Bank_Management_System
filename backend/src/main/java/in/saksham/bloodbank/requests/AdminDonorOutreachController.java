package in.saksham.bloodbank.requests;

import java.util.List;

import in.saksham.bloodbank.requests.dto.DonorOutreachCreateRequest;
import in.saksham.bloodbank.requests.dto.DonorOutreachResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/requests/{requestId}/donor-outreach")
public class AdminDonorOutreachController {
    private final DonorOutreachService service;
    public AdminDonorOutreachController(DonorOutreachService service) { this.service = service; }

    @GetMapping
    public List<DonorOutreachResponse> list(@PathVariable Long requestId) { return service.list(requestId); }

    @GetMapping("/pledges")
    public List<DonorOutreachService.ActiveDonorPledge> pledges(@PathVariable Long requestId) {
        return service.listActivePledges(requestId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DonorOutreachResponse record(@PathVariable Long requestId, @Valid @RequestBody DonorOutreachCreateRequest input) {
        return service.record(requestId, input);
    }
}
