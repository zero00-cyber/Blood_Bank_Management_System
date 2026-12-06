package in.saksham.bloodbank.repository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import in.saksham.bloodbank.domain.BloodRequest;
import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.RequestStatus;

public interface BloodRequestRepository extends JpaRepository<BloodRequest, Long> {
    List<BloodRequest> findByRequesterIdOrderByCreatedAtDesc(Long requesterId);
    List<BloodRequest> findByStatusOrderByCreatedAtAsc(RequestStatus status);
    Optional<BloodRequest> findByIdAndRequester_Account_Id(Long id, Long accountId);
    List<BloodRequest> findByBloodGroupAndStatusInOrderByCreatedAtDesc(BloodGroup bloodGroup, Collection<RequestStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from BloodRequest r where r.id = :id")
    Optional<BloodRequest> findByIdForUpdate(@Param("id") Long id);

    @Query("select coalesce(sum(r.unitsRequested), 0) from BloodRequest r where r.status = :status")
    long sumUnitsRequestedByStatus(@Param("status") RequestStatus status);
}
