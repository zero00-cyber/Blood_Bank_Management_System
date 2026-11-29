package in.saksham.bloodbank.requests;

import java.util.List;

import in.saksham.bloodbank.requests.dto.AdminBloodRequestResponse;
import in.saksham.bloodbank.requests.dto.RequestStatusUpdateRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/requests")
public class AdminBloodRequestController {
    private final BloodRequestService service;
    public AdminBloodRequestController(BloodRequestService service) { this.service = service; }

    @GetMapping
    public List<AdminBloodRequestResponse> all() { return service.allForAdmin(); }

    @PatchMapping("/{requestId}/status")
    public AdminBloodRequestResponse update(@PathVariable Long requestId,
                                             @Valid @RequestBody RequestStatusUpdateRequest input) {
        return service.updateStatus(requestId, input.status());
    }
}
