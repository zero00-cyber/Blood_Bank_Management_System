package in.saksham.bloodbank.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import in.saksham.bloodbank.domain.Account;
import in.saksham.bloodbank.domain.AccountRole;
import java.util.List;

public interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<Account> findByRoleAndEnabledTrue(AccountRole role);
    long countByRoleAndEnabledTrue(AccountRole role);
}
