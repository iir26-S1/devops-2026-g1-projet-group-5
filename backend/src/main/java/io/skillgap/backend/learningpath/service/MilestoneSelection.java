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
 * competency is kept. Candidates are ranked by prerequisite order first so the roadmap starts with the
 * competency that has to be learned first.
 */
final class MilestoneSelection {

    private MilestoneSelection() {
    }

    static List<RecommendedCourseResponse> selectedCandidates(LearningPathResponse response) {
        MilestoneOrdering.PrerequisiteGraph graph = prerequisiteGraph(response);
        Comparator<RecommendedCourseResponse> roadmapOrder = graph
                .comparator(
                        MilestoneSelection::closedCompetency,
                        MilestoneSelection::difficulty,
                        RecommendedCourseResponse::title)
                .thenComparing(Comparator.comparing(RecommendedCourseResponse::confidenceScore).reversed());

        Map<String, RecommendedCourseResponse> byCompetency = new LinkedHashMap<>();
        response.recommendations().stream()
                .filter(course -> course.targetSkillId() != null)
                .sorted(roadmapOrder)
                .forEach(course -> byCompetency.putIfAbsent(closedCompetency(course), course));
        return List.copyOf(byCompetency.values());
    }

    static MilestoneOrdering.PrerequisiteGraph prerequisiteGraph(LearningPathResponse response) {
        Map<String, List<String>> declared = new LinkedHashMap<>();
        for (RecommendedCourseResponse course : response.recommendations()) {
            List<String> skills = course.targetSkills() == null ? List.of() : course.targetSkills();
            declared.put(candidateKey(course), skills);
        }
        return MilestoneOrdering.PrerequisiteGraph.of(declared);
    }

    static String closedCompetency(RecommendedCourseResponse course) {
        if (course.targetSkills() == null || course.targetSkills().isEmpty()) {
            return course.title();
        }
        return course.targetSkills().get(0);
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
