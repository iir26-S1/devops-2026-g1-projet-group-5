package io.skillgap.backend.account.repository;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.service.AccountSecurityState;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    boolean existsByEmail(String email);

    Optional<UserAccount> findByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT user FROM UserAccount user WHERE user.id = :userId")
    Optional<UserAccount> findForAssessmentStart(@Param("userId") Long userId);

    @EntityGraph(attributePaths = {"targetJob"})
    @Query("""
            SELECT user FROM UserAccount user
            WHERE (:search IS NULL
                OR LOWER(user.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(user.email) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:role IS NULL OR user.role = :role)
            """)
    Page<UserAccount> findForAdministration(
            @Param("search") String search,
            @Param("role") UserRole role,
            Pageable pageable
    );

    @Query("""
            SELECT new io.skillgap.backend.account.service.AccountSecurityState(user.role, user.securityVersion)
            FROM UserAccount user
            WHERE user.id = :userId
            """)
    Optional<AccountSecurityState> findSecurityStateById(@Param("userId") Long userId);
}

