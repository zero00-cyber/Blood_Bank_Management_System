package in.saksham.bloodbank.assistant.dto;

import in.saksham.bloodbank.assistant.AssistantMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AssistantChatRequest(@NotBlank @Size(max = 1500) String message, AssistantMode mode) {}
