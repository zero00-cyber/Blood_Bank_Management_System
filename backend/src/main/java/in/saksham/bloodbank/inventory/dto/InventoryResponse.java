package in.saksham.bloodbank.inventory.dto;

import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.BloodComponent;

public record InventoryResponse(BloodGroup bloodGroup, BloodComponent component, int unitsAvailable) {
}
