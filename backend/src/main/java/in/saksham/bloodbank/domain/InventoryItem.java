package in.saksham.bloodbank.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "inventory_items")
public class InventoryItem extends BaseEntity {

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "blood_group", nullable = false, unique = true, length = 20)
    private BloodGroup bloodGroup;

    @Min(0)
    @Column(name = "units_available", nullable = false)
    private int unitsAvailable;

    protected InventoryItem() {
    }

    public InventoryItem(BloodGroup bloodGroup, int unitsAvailable) {
        this.bloodGroup = bloodGroup;
        this.unitsAvailable = unitsAvailable;
    }

    public BloodGroup getBloodGroup() { return bloodGroup; }
    public int getUnitsAvailable() { return unitsAvailable; }

    public void setUnitsAvailable(int unitsAvailable) { this.unitsAvailable = unitsAvailable; }
}
