package in.saksham.bloodbank.requests;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

import in.saksham.bloodbank.domain.DocumentReviewStatus;
import in.saksham.bloodbank.domain.RequestDocument;
import in.saksham.bloodbank.repository.BloodRequestRepository;
import in.saksham.bloodbank.repository.RequestDocumentRepository;
import in.saksham.bloodbank.requests.dto.RequestDocumentResponse;
import in.saksham.bloodbank.requests.dto.BloodRequestCreateRequest;
import in.saksham.bloodbank.requests.dto.BloodRequestResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RequestDocumentService {
    private static final long MAX_BYTES = 10L * 1024 * 1024;
    private final RequestDocumentRepository documents;
    private final BloodRequestRepository requests;
    private final BloodRequestService requestService;
    private final Path storageDirectory;

    public RequestDocumentService(RequestDocumentRepository documents, BloodRequestRepository requests,
            BloodRequestService requestService,
            @Value("${app.storage.request-documents-directory:${user.home}/AppData/Local/SakshamBloodBank/request-documents}") String directory) {
        this.documents = documents;
        this.requests = requests;
        this.requestService = requestService;
        this.storageDirectory = Paths.get(directory).toAbsolutePath().normalize();
    }

    @Transactional
    public RequestDocumentResponse upload(Long accountId, Long requestId, MultipartFile file) {
        requestService.requireOwnedRequest(requestId, accountId);
        if (file == null || file.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a document to upload.");
        if (file.getSize() > MAX_BYTES) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Documents must be 10 MB or smaller.");
        String contentType = detectAllowedType(file);
        String originalName = safeFilename(file.getOriginalFilename());
        String key = UUID.randomUUID().toString();
        Path destination = storageDirectory.resolve(key).normalize();
        if (!destination.startsWith(storageDirectory)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid document name.");
        try {
            Files.createDirectories(storageDirectory);
            Files.copy(file.getInputStream(), destination);
            RequestDocument saved = documents.save(new RequestDocument(
                    requests.findById(requestId).orElseThrow(), key, originalName, contentType));
            return toResponse(saved);
        } catch (IOException e) {
            try { Files.deleteIfExists(destination); } catch (IOException ignored) { }
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to store the uploaded document.");
        } catch (RuntimeException e) {
            try { Files.deleteIfExists(destination); } catch (IOException ignored) { }
            throw e;
        }
    }

    @Transactional
    public BloodRequestResponse createRequestWithDocument(Long accountId, BloodRequestCreateRequest input, MultipartFile file) {
        validateUpload(file);
        BloodRequestResponse created = requestService.create(accountId, input);
        upload(accountId, created.id(), file);
        return created;
    }

    public void validateUpload(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a document to upload.");
        if (file.getSize() > MAX_BYTES) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Documents must be 10 MB or smaller.");
        detectAllowedType(file);
    }

    @Transactional(readOnly = true)
    public List<RequestDocumentResponse> mine(Long accountId, Long requestId) {
        requestService.requireOwnedRequest(requestId, accountId);
        return documents.findByBloodRequestIdOrderByCreatedAtAsc(requestId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<RequestDocumentResponse> forAdmin(Long requestId) {
        if (!requests.existsById(requestId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Blood request was not found.");
        return documents.findByBloodRequestIdOrderByCreatedAtAsc(requestId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public StoredDocument readForAdmin(Long documentId) {
        RequestDocument doc = documents.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document was not found."));
        return read(doc);
    }

    @Transactional(readOnly = true)
    public StoredDocument readForOwner(Long accountId, Long documentId) {
        RequestDocument doc = documents.findByIdAndBloodRequest_Requester_Account_Id(documentId, accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document was not found."));
        return read(doc);
    }

    @Transactional
    public RequestDocumentResponse review(Long documentId, DocumentReviewStatus status) {
        if (status == DocumentReviewStatus.PENDING) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A reviewed document must be ACCEPTED or REJECTED.");
        RequestDocument doc = documents.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document was not found."));
        doc.setReviewStatus(status);
        return toResponse(doc);
    }

    private StoredDocument read(RequestDocument doc) {
        Path path = storageDirectory.resolve(doc.getStorageKey()).normalize();
        if (!path.startsWith(storageDirectory)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document was not found.");
        try {
            return new StoredDocument(doc.getOriginalFilename(), doc.getContentType(), Files.readAllBytes(path));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document file is unavailable.");
        }
    }

    private String detectAllowedType(MultipartFile file) {
        try {
            byte[] h = file.getInputStream().readNBytes(8);
            if (h.length >= 5 && h[0] == '%' && h[1] == 'P' && h[2] == 'D' && h[3] == 'F' && h[4] == '-') return "application/pdf";
            if (h.length >= 3 && (h[0] & 255) == 255 && (h[1] & 255) == 216 && (h[2] & 255) == 255) return "image/jpeg";
            if (h.length >= 8 && (h[0] & 255) == 137 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G' && (h[4] & 255) == 13 && (h[5] & 255) == 10 && (h[6] & 255) == 26 && (h[7] & 255) == 10) return "image/png";
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Upload a PDF, JPEG, or PNG document.");
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to read the uploaded document.");
        }
    }

    private String safeFilename(String filename) {
        if (filename == null || filename.isBlank()) return "authorization-document";
        String name = filename.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9._ -]", "_");
        return name.length() > 255 ? name.substring(name.length() - 255) : name;
    }

    private RequestDocumentResponse toResponse(RequestDocument doc) {
        return new RequestDocumentResponse(doc.getId(), doc.getBloodRequest().getId(), doc.getOriginalFilename(),
                doc.getContentType(), doc.getReviewStatus(), doc.getCreatedAt());
    }

    public record StoredDocument(String filename, String contentType, byte[] bytes) {}
}
