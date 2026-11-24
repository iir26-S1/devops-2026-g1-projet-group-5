package io.skillgap.backend.recommendation.domain;

import java.util.List;

/**
 * Default {@link SkillLevelProvider} while US-07 is not merged.
 *
 * <p>It always reports that no assessment exists. It never returns invented levels and never reads
 * the recommendation request, so a client cannot promote unchecked numbers into assessed data.
 */
public class UnavailableSkillLevelProvider implements SkillLevelProvider {

    @Override
    public List<AssessedSkillLevel> assessedLevels(long learnerId) {
        return List.of();
    }

    @Override
    public List<Long> acquiredSkillIds(long learnerId) {
        return List.of();
    }
}
