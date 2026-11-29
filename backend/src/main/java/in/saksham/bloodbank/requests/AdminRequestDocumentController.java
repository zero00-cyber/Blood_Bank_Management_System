package in.saksham.bloodbank.requests;

import java.util.List;

import in.saksham.bloodbank.requests.dto.DocumentReviewRequest;
import in.saksham.bloodbank.requests.dto.RequestDocumentResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/requests")
public class AdminRequestDocumentController {
    private final RequestDocumentService service;
    public AdminRequestDocumentController(RequestDocumentService service) { this.service = service; }

    @GetMapping("/{requestId}/documents")
    public List<RequestDocumentResponse> list(@PathVariable Long requestId) { return service.forAdmin(requestId); }

    @GetMapping("/documents/{documentId}/file")
    public ResponseEntity<byte[]> download(@PathVariable Long documentId) {
        return RequestDocumentController.response(service.readForAdmin(documentId));
    }

    @PatchMapping("/documents/{documentId}/review")
    public RequestDocumentResponse review(@PathVariable Long documentId, @Valid @RequestBody DocumentReviewRequest input) {
        return service.review(documentId, input.status());
    }
}
