package io.skillgap.backend.learningpath.service;

import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import java.util.Comparator;
import java.util.function.Function;

/**
 * Orders curriculum candidates by difficulty, then by competency name and resource title.
 *
 * <p>The catalog declares which competencies a resource covers but not which competency requires
 * another, so no prerequisite ordering is applied. Difficulty is the only ordering signal available
 * before a competency name is assigned, which keeps the roadmap deterministic.
 */
final class MilestoneOrdering {

    static final Comparator<ResourceDifficulty> DIFFICULTY_RANK = Comparator.comparingInt(ResourceDifficulty::ordinal);

    private MilestoneOrdering() {
    }

    /**
     * Creates the ordering comparator for the supplied candidates.
     *
     * @param competency the competency a candidate closes
     * @param difficulty the difficulty of a candidate
     * @param title the title of a candidate
     */
    static <T> Comparator<T> comparator(
            Function<T, String> competency,
            Function<T, ResourceDifficulty> difficulty,
            Function<T, String> title
    ) {
        return Comparator
                .comparing(difficulty, DIFFICULTY_RANK)
                .thenComparing(competency)
                .thenComparing(title);
    }
}