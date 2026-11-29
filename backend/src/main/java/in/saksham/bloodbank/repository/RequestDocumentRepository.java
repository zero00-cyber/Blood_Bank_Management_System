package in.saksham.bloodbank.repository;

import java.util.List;
import java.util.Optional;

import in.saksham.bloodbank.domain.RequestDocument;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RequestDocumentRepository extends JpaRepository<RequestDocument, Long> {
    List<RequestDocument> findByBloodRequestIdOrderByCreatedAtAsc(Long requestId);
    Optional<RequestDocument> findByIdAndBloodRequest_Requester_Account_Id(Long id, Long accountId);
}
