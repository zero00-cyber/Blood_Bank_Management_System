package in.saksham.bloodbank.inventory.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record InventoryUnitsReceivedRequest(@Min(1) @Max(100000) int unitsAdded) { }
