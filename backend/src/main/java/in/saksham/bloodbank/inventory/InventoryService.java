package in.saksham.bloodbank.inventory;

import java.util.List;

import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.BloodComponent;
import in.saksham.bloodbank.domain.ComponentInventoryItem;
import in.saksham.bloodbank.domain.DonorAvailability;
import in.saksham.bloodbank.domain.InventoryItem;
import in.saksham.bloodbank.inventory.dto.AvailabilityResponse;
import in.saksham.bloodbank.inventory.dto.InventoryResponse;
import in.saksham.bloodbank.repository.DonorProfileRepository;
import in.saksham.bloodbank.repository.InventoryItemRepository;
import in.saksham.bloodbank.repository.ComponentInventoryItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InventoryService {

    private static final List<String> SAMPLE_ALTERNATIVES = List.of(
            "Sample Alternative Blood Bank 1 (demo data)",
            "Sample Alternative Blood Bank 2 (demo data)");

    private final InventoryItemRepository inventoryItemRepository;
    private final ComponentInventoryItemRepository componentInventoryRepository;
    private final DonorProfileRepository donorProfileRepository;

    public InventoryService(InventoryItemRepository inventoryItemRepository,
                            ComponentInventoryItemRepository componentInventoryRepository,
                            DonorProfileRepository donorProfileRepository) {
        this.inventoryItemRepository = inventoryItemRepository;
        this.componentInventoryRepository = componentInventoryRepository;
        this.donorProfileRepository = donorProfileRepository;
    }

    @Transactional(readOnly = true)
    public List<InventoryResponse> getInventory() {
        List<InventoryResponse> rows = new java.util.ArrayList<>();
        inventoryItemRepository.findAll().stream().map(this::toResponse).forEach(rows::add);
        componentInventoryRepository.findAll().stream().map(this::toResponse).forEach(rows::add);
        return rows.stream().sorted(java.util.Comparator.comparing((InventoryResponse item) -> item.component().name())
                .thenComparing(item -> item.bloodGroup().name())).toList();
    }

    @Transactional
    public InventoryResponse updateInventory(BloodGroup bloodGroup, BloodComponent component, int unitsAvailable) {
        if (component == BloodComponent.WHOLE_BLOOD) {
            InventoryItem item = inventoryItemRepository.findByBloodGroup(bloodGroup)
                    .orElseGet(() -> new InventoryItem(bloodGroup, unitsAvailable));
            item.setUnitsAvailable(unitsAvailable);
            return toResponse(inventoryItemRepository.save(item));
        }
        ComponentInventoryItem item = componentInventoryRepository.findByBloodGroupAndComponent(bloodGroup, component)
                .orElseGet(() -> new ComponentInventoryItem(bloodGroup, component, unitsAvailable));
        item.setUnitsAvailable(unitsAvailable);
        return toResponse(componentInventoryRepository.save(item));
    }

    @Transactional
    public InventoryResponse addReceivedUnits(BloodGroup bloodGroup, BloodComponent component, int unitsAdded) {
        int current = availableUnits(bloodGroup, component);
        if (current > 100000 - unitsAdded) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The resulting stock cannot exceed 100,000 units.");
        }
        return updateInventory(bloodGroup, component, current + unitsAdded);
    }

    @Transactional
    public int deductAvailableUnits(BloodGroup bloodGroup, BloodComponent component, int unitsRequested) {
        if (unitsRequested <= 0) return 0;
        if (component == BloodComponent.WHOLE_BLOOD) {
            return inventoryItemRepository.findWithLockingByBloodGroup(bloodGroup).map(item -> {
                int deducted = Math.min(item.getUnitsAvailable(), unitsRequested);
                item.setUnitsAvailable(item.getUnitsAvailable() - deducted);
                return deducted;
            }).orElse(0);
        }
        return componentInventoryRepository.findWithLockingByBloodGroupAndComponent(bloodGroup, component).map(item -> {
            int deducted = Math.min(item.getUnitsAvailable(), unitsRequested);
            item.setUnitsAvailable(item.getUnitsAvailable() - deducted);
            return deducted;
        }).orElse(0);
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse checkAvailability(BloodGroup bloodGroup, BloodComponent component, int unitsRequested) {
        int unitsAvailable = availableUnits(bloodGroup, component);
        if (unitsAvailable >= unitsRequested) {
            return new AvailabilityResponse(bloodGroup, component, unitsRequested, unitsAvailable, AvailabilityResult.IN_STOCK,
                    true, false, false, List.of());
        }

        boolean donorsAvailable = component == BloodComponent.WHOLE_BLOOD
                && donorProfileRepository.countByBloodGroupAndAvailability(bloodGroup, DonorAvailability.AVAILABLE) > 0;
        if (donorsAvailable) {
            return new AvailabilityResponse(bloodGroup, component, unitsRequested, unitsAvailable,
                    AvailabilityResult.POTENTIAL_DONORS_AVAILABLE, false, true, false, List.of());
        }

        return new AvailabilityResponse(bloodGroup, component, unitsRequested, unitsAvailable,
                AvailabilityResult.ALTERNATIVE_BANKS_AVAILABLE, false, false, true, SAMPLE_ALTERNATIVES);
    }

    @Transactional(readOnly = true)
    public boolean hasPotentialDonor(BloodGroup bloodGroup, BloodComponent component) {
        return component == BloodComponent.WHOLE_BLOOD
                && donorProfileRepository.countByBloodGroupAndAvailability(bloodGroup, DonorAvailability.AVAILABLE) > 0;
    }

    @Transactional(readOnly = true)
    public int availableUnits(BloodGroup bloodGroup, BloodComponent component) {
        return (component == BloodComponent.WHOLE_BLOOD
                ? inventoryItemRepository.findByBloodGroup(bloodGroup).map(InventoryItem::getUnitsAvailable)
                : componentInventoryRepository.findByBloodGroupAndComponent(bloodGroup, component).map(ComponentInventoryItem::getUnitsAvailable))
                .orElse(0);
    }

    private InventoryResponse toResponse(InventoryItem item) {
        return new InventoryResponse(item.getBloodGroup(), BloodComponent.WHOLE_BLOOD, item.getUnitsAvailable());
    }

    private InventoryResponse toResponse(ComponentInventoryItem item) {
        return new InventoryResponse(item.getBloodGroup(), item.getComponent(), item.getUnitsAvailable());
    }
}
