package in.saksham.bloodbank.requests;

import java.util.List;

import in.saksham.bloodbank.requests.dto.RequestDocumentResponse;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/user/requests/{requestId}/documents")
public class RequestDocumentController {
    private final RequestDocumentService service;
    public RequestDocumentController(RequestDocumentService service) { this.service = service; }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public RequestDocumentResponse upload(@AuthenticationPrincipal Jwt jwt, @PathVariable Long requestId,
                                          @RequestPart("file") MultipartFile file) {
        return service.upload(accountId(jwt), requestId, file);
    }

    @GetMapping
    public List<RequestDocumentResponse> mine(@AuthenticationPrincipal Jwt jwt, @PathVariable Long requestId) {
        return service.mine(accountId(jwt), requestId);
    }

    @GetMapping("/{documentId}/file")
    public ResponseEntity<byte[]> download(@AuthenticationPrincipal Jwt jwt, @PathVariable Long documentId) {
        return response(service.readForOwner(accountId(jwt), documentId));
    }

    private Long accountId(Jwt jwt) { return ((Number) jwt.getClaim("accountId")).longValue(); }
    static ResponseEntity<byte[]> response(RequestDocumentService.StoredDocument file) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file.filename()).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store").body(file.bytes());
    }
}
