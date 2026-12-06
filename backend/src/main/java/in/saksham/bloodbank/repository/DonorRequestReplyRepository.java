package in.saksham.bloodbank.repository;

import java.util.Optional;
import java.util.List;

import in.saksham.bloodbank.domain.DonorRequestReply;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DonorRequestReplyRepository extends JpaRepository<DonorRequestReply, Long> {
    Optional<DonorRequestReply> findByBloodRequestIdAndDonorProfileId(Long requestId, Long donorProfileId);
    int countByBloodRequestIdAndAcceptedTrueAndPledgeActiveTrue(Long requestId);
    List<DonorRequestReply> findByBloodRequestIdAndAcceptedTrueAndPledgeActiveTrueOrderByCreatedAtAsc(Long requestId);
}
