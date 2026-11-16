package io.skillgap.backend.account.repository;

import io.skillgap.backend.account.domain.UserAccount;
import java.util.Optional;
import io.skillgap.backend.account.domain.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    boolean existsByEmail(String email);

    Optional<UserAccount> findByEmail(String email);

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
}
