package io.skillgap.backend.learningpath.service;

import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Orders curriculum candidates by prerequisite relationships between competencies,
 * then by difficulty and competency name.
 *
 * <p>Every competency the roadmap can reach is a vertex. The catalog declares the competencies of a
 * resource in catalog order, so a pair of adjacent competencies is read as a prerequisite edge
 * {@code later -> earlier}. A candidate that introduces another candidate's competency depends on
 * it and is ordered after it; a dependency cycle is broken by the comparator instead of failing the
 * whole generation.
 */
final class MilestoneOrdering {

    static final Comparator<ResourceDifficulty> DIFFICULTY_RANK = Comparator.comparingInt(ResourceDifficulty::ordinal);

    private MilestoneOrdering() {
    }

    /**
     * @param vertices the competencies present in the generated roadmap
     * @param edges prerequisite edges {@code prerequisite -> dependent}
     */
    record PrerequisiteGraph(Set<String> vertices, Map<String, Set<String>> edges) {

        static PrerequisiteGraph of(Map<String, List<String>> declaredSkillsByCandidate) {
            Set<String> vertices = new LinkedHashSet<>();
            Map<String, Set<String>> edges = new HashMap<>();
            declaredSkillsByCandidate.values().forEach(skills -> skills.forEach(skill -> {
                vertices.add(skill);
                edges.computeIfAbsent(skill, ignored -> new LinkedHashSet<>());
            }));
            declaredSkillsByCandidate.values().forEach(skills -> {
                for (int index = 1; index < skills.size(); index++) {
                    String prerequisite = skills.get(index - 1);
                    String dependent = skills.get(index);
                    if (!prerequisite.equals(dependent)) {
                        edges.computeIfAbsent(dependent, ignored -> new LinkedHashSet<>()).add(prerequisite);
                    }
                }
            });
            return new PrerequisiteGraph(Set.copyOf(vertices), edges);
        }

        boolean hasEdge(String prerequisite, String dependent) {
            Set<String> prerequisites = edges.get(dependent);
            return prerequisites != null && prerequisites.contains(prerequisite);
        }

        /**
         * True when {@code prerequisite} must be ordered before {@code dependent}, directly or through
         * a chain of prerequisite edges, in the roadmap's own competencies only.
         */
        boolean mustPrecede(String prerequisite, String dependent) {
            if (prerequisite.equals(dependent)) {
                return false;
            }
            Set<String> visited = new HashSet<>();
            List<String> pending = new ArrayList<>();
            pending.add(dependent);
            while (!pending.isEmpty()) {
                String current = pending.remove(pending.size() - 1);
                if (!visited.add(current)) {
                    continue;
                }
                Set<String> direct = edges.get(current);
                if (direct == null) {
                    continue;
                }
                if (direct.contains(prerequisite)) {
                    return true;
                }
                direct.stream().filter(vertices::contains).forEach(pending::add);
            }
            return false;
        }

        /**
         * Creates the ordering comparator for the supplied candidates.
         *
         * @param competency the competency a candidate closes
         * @param difficulty the difficulty of a candidate
         * @param title the title of a candidate
         */
        <T> Comparator<T> comparator(
                Function<T, String> competency,
                Function<T, ResourceDifficulty> difficulty,
                Function<T, String> title
        ) {
            return (left, right) -> {
                String leftSkill = competency.apply(left);
                String rightSkill = competency.apply(right);
                if (mustPrecede(leftSkill, rightSkill)) {
                    return -1;
                }
                if (mustPrecede(rightSkill, leftSkill)) {
                    return 1;
                }
                int byDifficulty = DIFFICULTY_RANK.compare(difficulty.apply(left), difficulty.apply(right));
                if (byDifficulty != 0) {
                    return byDifficulty;
                }
                int byCompetency = leftSkill.compareTo(rightSkill);
                if (byCompetency != 0) {
                    return byCompetency;
                }
                return title.apply(left).compareTo(title.apply(right));
            };
        }
    }
}
