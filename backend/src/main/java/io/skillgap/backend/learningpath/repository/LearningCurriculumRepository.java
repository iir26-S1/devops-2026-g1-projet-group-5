package io.skillgap.backend.learningpath.repository;

import io.skillgap.backend.learningpath.domain.CurriculumStatus;
import io.skillgap.backend.learningpath.domain.LearningCurriculum;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LearningCurriculumRepository extends JpaRepository<LearningCurriculum, Long> {

    @EntityGraph(attributePaths = "milestones")
    @Query("""
            SELECT curriculum FROM LearningCurriculum curriculum
            WHERE curriculum.learnerId = :learnerId
              AND curriculum.targetJobId = :targetJobId
              AND curriculum.status = io.skillgap.backend.learningpath.domain.CurriculumStatus.ACTIVE
            """)
    Optional<LearningCurriculum> findActive(
            @Param("learnerId") Long learnerId,
            @Param("targetJobId") Long targetJobId
    );

    @EntityGraph(attributePaths = "milestones")
    Optional<LearningCurriculum> findWithMilestonesById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<LearningCurriculum> findLockedByLearnerIdAndTargetJobIdAndStatus(
            Long learnerId,
            Long targetJobId,
            CurriculumStatus status
    );
}
