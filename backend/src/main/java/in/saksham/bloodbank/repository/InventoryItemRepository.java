package in.saksham.bloodbank.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.InventoryItem;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {
    Optional<InventoryItem> findByBloodGroup(BloodGroup bloodGroup);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<InventoryItem> findWithLockingByBloodGroup(BloodGroup bloodGroup);
}
