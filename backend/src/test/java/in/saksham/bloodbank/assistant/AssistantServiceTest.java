package in.saksham.bloodbank.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import in.saksham.bloodbank.assistant.dto.AssistantChatRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class AssistantServiceTest {
    @Test
    void missingApiKeyFailsClosedWithoutSendingARequest() {
        AssistantService service = new AssistantService("", "gemini-3.5-flash-lite", "https://generativelanguage.googleapis.com/v1beta", 1, new ObjectMapper());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.chat(new AssistantChatRequest("What does the hospital address field mean?", AssistantMode.REQUEST_FORM)));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
    }
}
