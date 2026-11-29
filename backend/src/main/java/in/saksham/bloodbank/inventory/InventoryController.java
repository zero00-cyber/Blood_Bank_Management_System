package in.saksham.bloodbank.inventory;

import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.BloodComponent;
import in.saksham.bloodbank.inventory.dto.AvailabilityResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/availability")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/{bloodGroup}")
    public AvailabilityResponse checkAvailability(@PathVariable BloodGroup bloodGroup,
                                                  @RequestParam(defaultValue = "WHOLE_BLOOD") BloodComponent component,
                                                  @RequestParam(defaultValue = "1") @Min(1) @Max(20) int units) {
        return inventoryService.checkAvailability(bloodGroup, component, units);
    }
}
