package in.saksham.bloodbank.assistant.dto;

import in.saksham.bloodbank.assistant.AssistantMode;

public record AssistantChatResponse(String answer, AssistantMode mode, String privacyNotice,
                                    String decisionNotice) {}
