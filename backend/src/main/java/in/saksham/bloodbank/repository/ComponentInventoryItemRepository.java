package in.saksham.bloodbank.repository;

import java.util.Optional;

import in.saksham.bloodbank.domain.BloodComponent;
import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.ComponentInventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

public interface ComponentInventoryItemRepository extends JpaRepository<ComponentInventoryItem, Long> {
    Optional<ComponentInventoryItem> findByBloodGroupAndComponent(BloodGroup bloodGroup, BloodComponent component);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ComponentInventoryItem> findWithLockingByBloodGroupAndComponent(BloodGroup bloodGroup, BloodComponent component);
}
