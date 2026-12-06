package in.saksham.bloodbank.repository;

import java.time.LocalDate;
import java.util.List;

import in.saksham.bloodbank.domain.BloodCamp;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BloodCampRepository extends JpaRepository<BloodCamp, Long> {
    List<BloodCamp> findByDateGreaterThanEqualOrderByDateAscTimeAsc(LocalDate date);
    List<BloodCamp> findAllByOrderByDateAscTimeAsc();
}
