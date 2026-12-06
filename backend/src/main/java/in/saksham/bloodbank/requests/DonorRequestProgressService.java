package in.saksham.bloodbank.requests;

import in.saksham.bloodbank.domain.BloodRequest;
import in.saksham.bloodbank.inventory.InventoryService;
import in.saksham.bloodbank.repository.DonorRequestReplyRepository;
import org.springframework.stereotype.Service;

@Service
public class DonorRequestProgressService {
    private final InventoryService inventory;
    private final DonorRequestReplyRepository replies;

    public DonorRequestProgressService(InventoryService inventory, DonorRequestReplyRepository replies) {
        this.inventory = inventory;
        this.replies = replies;
    }

    public int unitsNeededFromDonors(BloodRequest request) {
        return Math.max(0, request.getUnitsRequested() - request.getUnitsAllocated()
                - inventory.availableUnits(request.getBloodGroup(), request.getComponent()));
    }

    public int unitsCommitted(Long requestId) {
        return replies.countByBloodRequestIdAndAcceptedTrueAndPledgeActiveTrue(requestId);
    }

    public int unitsStillNeeded(BloodRequest request) {
        return Math.max(0, unitsNeededFromDonors(request) - unitsCommitted(request.getId()));
    }
}
