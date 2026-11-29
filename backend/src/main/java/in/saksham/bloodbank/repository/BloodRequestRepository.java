package in.saksham.bloodbank.repository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

import org.springframework.data.jpa.repository.JpaRepository;
import in.saksham.bloodbank.domain.BloodRequest;
import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.RequestStatus;

public interface BloodRequestRepository extends JpaRepository<BloodRequest, Long> {
    List<BloodRequest> findByRequesterIdOrderByCreatedAtDesc(Long requesterId);
    List<BloodRequest> findByStatusOrderByCreatedAtAsc(RequestStatus status);
    Optional<BloodRequest> findByIdAndRequester_Account_Id(Long id, Long accountId);
    List<BloodRequest> findByBloodGroupAndStatusInOrderByCreatedAtDesc(BloodGroup bloodGroup, Collection<RequestStatus> statuses);
}
