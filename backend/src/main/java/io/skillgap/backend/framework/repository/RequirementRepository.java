package io.skillgap.backend.framework.repository;

import io.skillgap.backend.framework.domain.JobSkillRequirement;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RequirementRepository extends JpaRepository<JobSkillRequirement, Long> {

    boolean existsByJobIdAndSkillId(Long jobId, Long skillId);

    Optional<JobSkillRequirement> findByJobIdAndSkillId(Long jobId, Long skillId);

    void deleteByJobIdAndSkillId(Long jobId, Long skillId);
}
