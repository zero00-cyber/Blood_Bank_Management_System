package in.saksham.bloodbank.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "component_inventory_items", uniqueConstraints =
        @UniqueConstraint(name = "uk_component_inventory_group_component", columnNames = {"blood_group", "component"}))
public class ComponentInventoryItem extends BaseEntity {
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "blood_group", nullable = false, length = 20)
    private BloodGroup bloodGroup;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private BloodComponent component;

    @Min(0)
    @Column(name = "units_available", nullable = false)
    private int unitsAvailable;

    protected ComponentInventoryItem() { }

    public ComponentInventoryItem(BloodGroup bloodGroup, BloodComponent component, int unitsAvailable) {
        this.bloodGroup = bloodGroup;
        this.component = component;
        this.unitsAvailable = unitsAvailable;
    }

    public BloodGroup getBloodGroup() { return bloodGroup; }
    public BloodComponent getComponent() { return component; }
    public int getUnitsAvailable() { return unitsAvailable; }
    public void setUnitsAvailable(int unitsAvailable) { this.unitsAvailable = unitsAvailable; }
}
