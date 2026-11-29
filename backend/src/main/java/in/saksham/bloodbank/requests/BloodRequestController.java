package in.saksham.bloodbank.requests;

import java.util.List;

import in.saksham.bloodbank.requests.dto.BloodRequestCreateRequest;
import in.saksham.bloodbank.requests.dto.BloodRequestResponse;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RequestPart;

@RestController
@RequestMapping("/api/user/requests")
public class BloodRequestController {
    private final BloodRequestService service;
    private final RequestDocumentService documents;
    public BloodRequestController(BloodRequestService service, RequestDocumentService documents) { this.service = service; this.documents = documents; }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public BloodRequestResponse createWithDocument(@AuthenticationPrincipal Jwt jwt,
                                                   @Valid @RequestPart("request") BloodRequestCreateRequest input,
                                                   @RequestPart("file") MultipartFile file) {
        Long accountId = accountId(jwt);
        documents.validateUpload(file);
        BloodRequestResponse created = service.create(accountId, input);
        documents.upload(accountId, created.id(), file);
        return created;
    }

    @GetMapping
    public List<BloodRequestResponse> mine(@AuthenticationPrincipal Jwt jwt) { return service.mine(accountId(jwt)); }

    private Long accountId(Jwt jwt) { return ((Number) jwt.getClaim("accountId")).longValue(); }
}
