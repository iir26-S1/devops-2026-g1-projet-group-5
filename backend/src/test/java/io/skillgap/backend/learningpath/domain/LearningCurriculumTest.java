package io.skillgap.backend.learningpath.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LearningCurriculumTest {

    private static final Instant GENERATED_AT = Instant.parse("2026-01-01T00:00:00Z");

    private static LearningCurriculum curriculum() {
        return LearningCurriculum.create(7L, 3L, "DevOps Engineer", GENERATED_AT, "ML_MODEL", "ONLINE", "sha256:abc");
    }

    private static CurriculumMilestone milestone(int position) {
        return CurriculumMilestone.create(
                position,
                (long) position,
                "Milestone " + position,
                "Coursera",
                "https://www.coursera.org/learn/milestone-" + position,
                MilestoneAccessBadge.FREE,
                8,
                ResourceDifficulty.BEGINNER,
                11L + position,
                "Docker",
                2,
                4,
                false,
                null);
    }

    @Test
    void progressPercentage_whenNoMilestoneIsCompleted_shouldBeZero() {
        LearningCurriculum curriculum = curriculum();
        curriculum.addMilestone(milestone(1));
        curriculum.addMilestone(milestone(2));

        assertThat(curriculum.getProgressPercentage()).isZero();
        assertThat(curriculum.isFullyCompleted()).isFalse();
    }

    @Test
    void progressPercentage_whenOneOfThreeMilestonesIsCompleted_shouldRoundToThirtyThree() {
        LearningCurriculum curriculum = curriculum();
        curriculum.addMilestone(milestone(1));
        curriculum.addMilestone(milestone(2));
        curriculum.addMilestone(milestone(3));
        curriculum.getMilestones().get(0).recordCompletion(true, Instant.now());

        assertThat(curriculum.getCompletedMilestoneCount()).isEqualTo(1);
        assertThat(curriculum.getProgressPercentage()).isEqualTo(33);
    }

    @Test
    void progressPercentage_whenEveryMilestoneIsCompleted_shouldBeHundred() {
        LearningCurriculum curriculum = curriculum();
        curriculum.addMilestone(milestone(1));
        curriculum.addMilestone(milestone(2));
        curriculum.getMilestones().forEach(item -> item.recordCompletion(true, Instant.now()));

        assertThat(curriculum.getProgressPercentage()).isEqualTo(100);
        assertThat(curriculum.isFullyCompleted()).isTrue();
    }

    @Test
    void recordCompletion_whenCompletionIsReverted_shouldClearCompletedAtAndDropProgress() {
        LearningCurriculum curriculum = curriculum();
        curriculum.addMilestone(milestone(1));
        curriculum.addMilestone(milestone(2));
        CurriculumMilestone first = curriculum.getMilestones().get(0);
        first.recordCompletion(true, Instant.now());
        first.recordCompletion(false, Instant.now());

        assertThat(curriculum.getProgressPercentage()).isZero();
        assertThat(first.isCompleted()).isFalse();
        assertThat(first.getCompletedAt()).isNull();
    }

    @Test
    void addMilestone_shouldExposeEveryMilestoneWithItsPosition() {
        LearningCurriculum curriculum = curriculum();
        curriculum.addMilestone(milestone(2));
        curriculum.addMilestone(milestone(1));

        assertThat(curriculum.getMilestones()).extracting(CurriculumMilestone::getPosition).containsExactly(2, 1);
        assertThat(curriculum.getTotalMilestoneCount()).isEqualTo(2);
    }

    @Test
    void supersede_whenCurriculumIsAlreadySuperseded_shouldFail() {
        LearningCurriculum curriculum = curriculum();
        curriculum.supersede();

        assertThat(curriculum.isActive()).isFalse();
        assertThatThrownBy(curriculum::supersede).isInstanceOf(IllegalStateException.class);
    }
}
