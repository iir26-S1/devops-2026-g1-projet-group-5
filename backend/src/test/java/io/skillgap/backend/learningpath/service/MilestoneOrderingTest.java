package io.skillgap.backend.learningpath.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;

class MilestoneOrderingTest {

    private record Candidate(String competency, ResourceDifficulty difficulty, String title) {
    }

    private static final Comparator<Candidate> ORDER = MilestoneOrdering.comparator(
            Candidate::competency, Candidate::difficulty, Candidate::title);

    @Test
    void comparator_whenDifficultyDiffers_shouldOrderEasiestFirst() {
        List<Candidate> candidates = new ArrayList<>(List.of(
                new Candidate("Docker", ResourceDifficulty.ADVANCED, "Docker Deep Dive"),
                new Candidate("Kubernetes", ResourceDifficulty.BEGINNER, "Kubernetes Basics"),
                new Candidate("Terraform", ResourceDifficulty.INTERMEDIATE, "Terraform Modules")));
        candidates.sort(ORDER);

        assertThat(candidates).extracting(Candidate::competency)
                .containsExactly("Kubernetes", "Terraform", "Docker");
    }

    @Test
    void comparator_whenCatalogListsSeveralCompetencies_shouldNotInventPrerequisiteOrdering() {
        List<Candidate> candidates = new ArrayList<>(List.of(
                new Candidate("Kubernetes", ResourceDifficulty.BEGINNER, "Kubernetes Basics"),
                new Candidate("Docker", ResourceDifficulty.ADVANCED, "Docker Deep Dive")));
        candidates.sort(ORDER);

        assertThat(candidates).extracting(Candidate::competency).containsExactly("Kubernetes", "Docker");
    }

    @Test
    void comparator_whenDifficultyIsEqual_shouldOrderByCompetencyThenTitle() {
        List<Candidate> candidates = new ArrayList<>(List.of(
                new Candidate("Terraform", ResourceDifficulty.BEGINNER, "Terraform Basics"),
                new Candidate("Docker", ResourceDifficulty.BEGINNER, "Docker Part Two"),
                new Candidate("Docker", ResourceDifficulty.BEGINNER, "Docker Part One")));
        candidates.sort(ORDER);

        assertThat(candidates)
                .extracting(Candidate::competency, Candidate::title)
                .containsExactly(
                        tuple("Docker", "Docker Part One"),
                        tuple("Docker", "Docker Part Two"),
                        tuple("Terraform", "Terraform Basics"));
    }
}