package io.skillgap.backend.learningpath.repository;

import io.skillgap.backend.learningpath.domain.CurriculumMilestone;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CurriculumMilestoneRepository extends JpaRepository<CurriculumMilestone, Long> {

    @EntityGraph(attributePaths = "curriculum")
    Optional<CurriculumMilestone> findWithCurriculumById(Long id);
}
