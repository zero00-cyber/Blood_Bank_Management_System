package in.saksham.bloodbank.requests;

import in.saksham.bloodbank.domain.RequestStatus;

final class RequestStatusPolicy {
    private RequestStatusPolicy() {}

    static boolean canTransition(RequestStatus current, RequestStatus next) {
        if (current == next) return true;
        return switch (current) {
            case SUBMITTED -> next == RequestStatus.UNDER_REVIEW || next == RequestStatus.REJECTED;
            case UNDER_REVIEW -> next == RequestStatus.APPROVED || next == RequestStatus.REJECTED;
            case APPROVED -> next == RequestStatus.FULFILLED;
            case REJECTED, FULFILLED -> false;
        };
    }
}
