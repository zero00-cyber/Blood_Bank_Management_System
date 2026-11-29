package in.saksham.bloodbank.requests;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import in.saksham.bloodbank.domain.RequestStatus;
import org.junit.jupiter.api.Test;

class RequestStatusPolicyTest {
    @Test
    void permitsExpectedReviewWorkflow() {
        assertTrue(RequestStatusPolicy.canTransition(RequestStatus.SUBMITTED, RequestStatus.UNDER_REVIEW));
        assertTrue(RequestStatusPolicy.canTransition(RequestStatus.UNDER_REVIEW, RequestStatus.APPROVED));
        assertTrue(RequestStatusPolicy.canTransition(RequestStatus.APPROVED, RequestStatus.FULFILLED));
        assertTrue(RequestStatusPolicy.canTransition(RequestStatus.SUBMITTED, RequestStatus.REJECTED));
    }

    @Test
    void doesNotReopenRejectedOrFulfilledRequests() {
        assertFalse(RequestStatusPolicy.canTransition(RequestStatus.REJECTED, RequestStatus.UNDER_REVIEW));
        assertFalse(RequestStatusPolicy.canTransition(RequestStatus.FULFILLED, RequestStatus.APPROVED));
        assertFalse(RequestStatusPolicy.canTransition(RequestStatus.SUBMITTED, RequestStatus.APPROVED));
    }
}
