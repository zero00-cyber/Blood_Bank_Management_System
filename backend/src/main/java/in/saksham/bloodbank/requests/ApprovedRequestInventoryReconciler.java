package in.saksham.bloodbank.requests;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Applies stock allocation to requests approved before allocations were tracked. */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class ApprovedRequestInventoryReconciler implements ApplicationRunner {
    private final BloodRequestService requests;

    public ApprovedRequestInventoryReconciler(BloodRequestService requests) {
        this.requests = requests;
    }

    @Override
    public void run(ApplicationArguments args) {
        requests.reconcileApprovedAllocations();
    }
}
