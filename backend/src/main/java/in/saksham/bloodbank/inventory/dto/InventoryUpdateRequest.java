package in.saksham.bloodbank.inventory.dto;

import jakarta.validation.constraints.Min;

public record InventoryUpdateRequest(@Min(0) int unitsAvailable) {
}
