package in.saksham.bloodbank.requests.dto;

import java.time.LocalDate;
import in.saksham.bloodbank.domain.DonorResponseReason;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public record DonorRequestReplyInput(boolean accepted, DonorResponseReason reason,
                                     @Size(max = 500) String otherReason,
                                     @PastOrPresent LocalDate donationDateElsewhere) { }
