package in.saksham.bloodbank.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.DonorAvailability;
import in.saksham.bloodbank.domain.DonorProfile;

public interface DonorProfileRepository extends JpaRepository<DonorProfile, Long> {
    Optional<DonorProfile> findByUserProfileId(Long userProfileId);
    List<DonorProfile> findByBloodGroupAndAvailability(BloodGroup bloodGroup, DonorAvailability availability);
    List<DonorProfile> findByBloodGroupOrderByCreatedAtAsc(BloodGroup bloodGroup);
    long countByBloodGroupAndAvailability(BloodGroup bloodGroup, DonorAvailability availability);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from DonorProfile d where d.id = :id")
    Optional<DonorProfile> findByIdForUpdate(@Param("id") Long id);

    @Query("select coalesce(sum(d.bankDonationCount), 0) from DonorProfile d")
    long sumBankDonationCount();
}
