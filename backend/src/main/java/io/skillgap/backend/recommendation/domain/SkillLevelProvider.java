package io.skillgap.backend.recommendation.domain;

import java.util.List;

/**
 * Source of truth for a learner's assessed skill levels.
 *
 * <p>Levels used for a recommendation must originate from an assessment record, never from the
 * request payload. US-07 owns that write path; this port is the only seam that may supply levels.
 */
public interface SkillLevelProvider {

    List<AssessedSkillLevel> assessedLevels(long learnerId);

    List<Long> acquiredSkillIds(long learnerId);
}
