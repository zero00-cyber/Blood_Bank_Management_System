package in.saksham.bloodbank.assistant.dto;

import in.saksham.bloodbank.domain.BloodComponent;
import in.saksham.bloodbank.domain.BloodGroup;

public record RequestLetterExtractionResponse(BloodComponent component, BloodGroup bloodGroup,
                                              Integer unitsRequested, String hospitalName) {}
