package in.saksham.bloodbank.requests;

import in.saksham.bloodbank.domain.DonorRequestReply;
import in.saksham.bloodbank.requests.dto.DonorRequestReplyInput;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user/matches")
public class DonorRequestReplyController {
    private final DonorRequestReplyService service;
    public DonorRequestReplyController(DonorRequestReplyService service) { this.service = service; }

    @PostMapping("/{requestId}/reply")
    @ResponseStatus(HttpStatus.CREATED)
    public ReplyResponse reply(@AuthenticationPrincipal Jwt jwt, @PathVariable Long requestId,
                               @Valid @RequestBody DonorRequestReplyInput input) {
        Long accountId = ((Number) jwt.getClaim("accountId")).longValue();
        DonorRequestReply reply = service.respond(accountId, requestId, input);
        return new ReplyResponse(reply.isAccepted(), reply.getReason() == null ? null : reply.getReason().name());
    }

    public record ReplyResponse(boolean accepted, String reason) { }
}
