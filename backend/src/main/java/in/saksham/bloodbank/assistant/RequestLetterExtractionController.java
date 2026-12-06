package in.saksham.bloodbank.assistant;

import in.saksham.bloodbank.assistant.dto.RequestLetterExtractionResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/user/assistant")
public class RequestLetterExtractionController {
    private final AssistantService assistantService;

    public RequestLetterExtractionController(AssistantService assistantService) {
        this.assistantService = assistantService;
    }

    @PostMapping(value = "/request-letter", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public RequestLetterExtractionResponse extract(@RequestParam("file") MultipartFile file,
                                                   @RequestParam("consent") boolean consent) {
        if (!consent) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Consent is required before sending the letter to Gemini for extraction.");
        }
        return assistantService.extractRequestLetter(file);
    }
}
