package io.skillgap.backend.learningpath.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MilestoneOrderingTest {

    private record Candidate(String competency, ResourceDifficulty difficulty, String title) {
    }

    private static Comparator<Candidate> comparator(Map<String, List<String>> declaredSkills) {
        return MilestoneOrdering.PrerequisiteGraph.of(declaredSkills)
                .comparator(Candidate::competency, Candidate::difficulty, Candidate::title);
    }

    @Test
    void comparator_whenCompetencyIsDeclaredAfterAnother_shouldOrderPrerequisiteFirst() {
        Map<String, List<String>> declared = new LinkedHashMap<>();
        declared.put("course-a", List.of("Docker", "Kubernetes"));
        Comparator<Candidate> order = comparator(declared);

        List<Candidate> candidates = new ArrayList<>(List.of(
                new Candidate("Kubernetes", ResourceDifficulty.BEGINNER, "Kubernetes Basics"),
                new Candidate("Docker", ResourceDifficulty.ADVANCED, "Docker Deep Dive")));
        candidates.sort(order);

        assertThat(candidates).extracting(Candidate::competency).containsExactly("Docker", "Kubernetes");
    }

    @Test
    void comparator_whenNoPrerequisiteRelationshipExists_shouldOrderByDifficultyThenCompetency() {
        Map<String, List<String>> declared = new LinkedHashMap<>();
        declared.put("course-a", List.of("Terraform"));
        declared.put("course-b", List.of("CI/CD Pipelines"));
        Comparator<Candidate> order = comparator(declared);

        List<Candidate> candidates = new ArrayList<>(List.of(
                new Candidate("Terraform", ResourceDifficulty.ADVANCED, "Terraform Advanced"),
                new Candidate("Kubernetes", ResourceDifficulty.BEGINNER, "Kubernetes Basics"),
                new Candidate("CI/CD Pipelines", ResourceDifficulty.BEGINNER, "CI/CD Foundations")));
        candidates.sort(order);

        assertThat(candidates).extracting(Candidate::competency)
                .containsExactly("CI/CD Pipelines", "Kubernetes", "Terraform");
    }

    @Test
    void comparator_whenPrerequisiteChainIsLong_shouldOrderTheWholeChain() {
        Map<String, List<String>> declared = new LinkedHashMap<>();
        declared.put("course-a", List.of("Linux", "Docker", "Kubernetes"));
        Comparator<Candidate> order = comparator(declared);

        List<Candidate> candidates = new ArrayList<>(List.of(
                new Candidate("Kubernetes", ResourceDifficulty.BEGINNER, "Kubernetes Basics"),
                new Candidate("Docker", ResourceDifficulty.BEGINNER, "Docker Basics"),
                new Candidate("Linux", ResourceDifficulty.ADVANCED, "Linux Administration")));
        candidates.sort(order);

        assertThat(candidates).extracting(Candidate::competency)
                .containsExactly("Linux", "Docker", "Kubernetes");
    }

    @Test
    void comparator_whenPrerequisiteEdgesFormACycle_shouldStillProduceADeterministicOrder() {
        Map<String, List<String>> declared = new LinkedHashMap<>();
        declared.put("course-a", List.of("Docker", "Kubernetes"));
        declared.put("course-b", List.of("Kubernetes", "Docker"));
        Comparator<Candidate> order = comparator(declared);

        List<Candidate> candidates = new ArrayList<>(List.of(
                new Candidate("Kubernetes", ResourceDifficulty.BEGINNER, "Kubernetes Basics"),
                new Candidate("Docker", ResourceDifficulty.BEGINNER, "Docker Basics")));
        candidates.sort(order);

        assertThat(candidates).extracting(Candidate::competency).containsExactly("Docker", "Kubernetes");
    }
}
