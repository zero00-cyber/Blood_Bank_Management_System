package in.saksham.bloodbank.repository;

import java.util.List;
import java.util.Optional;
import in.saksham.bloodbank.domain.DonorOutreach;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DonorOutreachRepository extends JpaRepository<DonorOutreach, Long> {
    List<DonorOutreach> findByBloodRequestIdOrderByCreatedAtDesc(Long requestId);
    long countByDonor_IdAndDonationCompletedTrue(Long donorId);
    long countByDonationCompletedTrue();
    boolean existsByBloodRequest_IdAndDonor_IdAndDonationCompletedTrue(Long requestId, Long donorId);
    Optional<DonorOutreach> findFirstByDonor_IdAndDonationCompletedTrueOrderByUpdatedAtDesc(Long donorId);
}
