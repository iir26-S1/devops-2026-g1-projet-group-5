package io.skillgap.backend.learningpath.service;

import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import io.skillgap.backend.recommendation.web.dto.LearningPathResponse;
import io.skillgap.backend.recommendation.web.dto.RecommendedCourseResponse;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Selects the course that becomes the milestone of each targeted competency.
 *
 * <p>The recommendation engine scores courses against the whole roadmap, so several courses share a
 * competency. A milestone closes exactly one competency, therefore the highest scoring candidate per
 * target competency is kept. Candidates are keyed by {@code targetSkillId} so the milestone competency
 * is always the one the recommendation actually targeted.
 */
final class MilestoneSelection {

    private MilestoneSelection() {
    }

    static List<RecommendedCourseResponse> selectedCandidates(LearningPathResponse response) {
        Comparator<RecommendedCourseResponse> roadmapOrder =
                Comparator.comparing(RecommendedCourseResponse::confidenceScore).reversed()
                        .thenComparing(ordering());

        Map<Long, RecommendedCourseResponse> byTargetSkill = new LinkedHashMap<>();
        response.recommendations().stream()
                .filter(course -> course.targetSkillId() != null)
                .sorted(roadmapOrder)
                .forEach(course -> byTargetSkill.putIfAbsent(closedCompetencyId(course), course));
        return List.copyOf(byTargetSkill.values());
    }

    static Comparator<RecommendedCourseResponse> ordering() {
        return MilestoneOrdering.comparator(
                MilestoneSelection::closedCompetencyName,
                MilestoneSelection::difficulty,
                RecommendedCourseResponse::title);
    }

    static Long closedCompetencyId(RecommendedCourseResponse course) {
        if (course.targetSkillId() == null || course.targetSkillId() <= 0) {
            throw new CurriculumUnavailableException(
                    "The recommendation engine returned course " + course.courseId()
                            + " without a target competency identifier");
        }
        return course.targetSkillId();
    }

    /**
     * Name of the competency a candidate closes, resolved from the target profession requirements.
     *
     * @param course the recommended course
     * @param competencyNames competency names of the target profession, keyed by competency identifier
     */
    static String closedCompetencyName(RecommendedCourseResponse course, Map<Long, String> competencyNames) {
        Long competencyId = closedCompetencyId(course);
        String name = competencyNames.get(competencyId);
        if (name == null) {
            throw new CurriculumUnavailableException(
                    "Competency " + competencyId + " of recommended course " + course.courseId()
                            + " is not required by the learner's target profession");
        }
        return name;
    }

    private static String closedCompetencyName(RecommendedCourseResponse course) {
        // Ordering runs before the competency map is built, so it only needs a total order, not a name.
        return String.valueOf(closedCompetencyId(course));
    }

    static ResourceDifficulty difficulty(RecommendedCourseResponse course) {
        if (course.difficulty() == null) {
            return ResourceDifficulty.BEGINNER;
        }
        try {
            return ResourceDifficulty.valueOf(course.difficulty());
        } catch (IllegalArgumentException exception) {
            throw new CurriculumUnavailableException(
                    "The recommendation engine reported an unknown difficulty '" + course.difficulty()
                            + "' for course " + course.courseId(), exception);
        }
    }

    static String candidateKey(RecommendedCourseResponse course) {
        return course.courseId() == null ? course.title() : course.courseId();
    }
}
