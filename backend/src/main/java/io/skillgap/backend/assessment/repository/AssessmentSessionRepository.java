package io.skillgap.backend.assessment.repository;

import io.skillgap.backend.assessment.domain.AssessmentSession;
import io.skillgap.backend.assessment.domain.AssessmentSessionStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssessmentSessionRepository extends JpaRepository<AssessmentSession, Long> {

    Optional<AssessmentSession> findByIdAndLearnerId(Long id, Long learnerId);

    Optional<AssessmentSession> findFirstByLearnerIdAndStatusOrderByLastUpdatedAtDesc(
            Long learnerId,
            AssessmentSessionStatus status
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select session from AssessmentSession session
        where session.id = :id and session.learnerId = :learnerId
        """)
    Optional<AssessmentSession> findForUpdate(
            @Param("id") Long id,
            @Param("learnerId") Long learnerId
    );
}
