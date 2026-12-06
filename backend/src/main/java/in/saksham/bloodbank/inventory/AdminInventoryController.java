package in.saksham.bloodbank.inventory;

import java.util.List;

import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.BloodComponent;
import in.saksham.bloodbank.inventory.dto.InventoryResponse;
import in.saksham.bloodbank.inventory.dto.InventoryUpdateRequest;
import in.saksham.bloodbank.inventory.dto.InventoryUnitsReceivedRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/inventory")
public class AdminInventoryController {

    private final InventoryService inventoryService;

    public AdminInventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public List<InventoryResponse> getInventory() {
        return inventoryService.getInventory();
    }

    @PutMapping("/{bloodGroup}")
    public InventoryResponse updateInventory(@PathVariable BloodGroup bloodGroup,
                                             @Valid @RequestBody InventoryUpdateRequest request) {
        return inventoryService.updateInventory(bloodGroup, BloodComponent.WHOLE_BLOOD, request.unitsAvailable());
    }

    @PutMapping("/component/{component}/{bloodGroup}")
    public InventoryResponse updateComponentInventory(@PathVariable BloodComponent component,
                                                       @PathVariable BloodGroup bloodGroup,
                                                       @Valid @RequestBody InventoryUpdateRequest request) {
        return inventoryService.updateInventory(bloodGroup, component, request.unitsAvailable());
    }

    @PostMapping("/component/{component}/{bloodGroup}/receive")
    public InventoryResponse receiveComponentStock(@PathVariable BloodComponent component,
                                                    @PathVariable BloodGroup bloodGroup,
                                                    @Valid @RequestBody InventoryUnitsReceivedRequest request) {
        return inventoryService.addReceivedUnits(bloodGroup, component, request.unitsAdded());
    }
}
