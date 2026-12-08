package io.skillgap.backend.learningpath.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "learning_curricula")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LearningCurriculum {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "learner_id", nullable = false)
    private Long learnerId;

    @Column(name = "target_job_id", nullable = false)
    private Long targetJobId;

    @Column(name = "target_job_title", nullable = false, length = 200)
    private String targetJobTitle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CurriculumStatus status;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt;

    @Column(name = "recommendation_source", nullable = false, length = 20)
    private String recommendationSource;

    @Column(name = "model_status", nullable = false, length = 20)
    private String modelStatus;

    @Column(name = "model_version", nullable = false, length = 120)
    private String modelVersion;

    @OneToMany(mappedBy = "curriculum", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    @Getter(AccessLevel.NONE)
    private List<CurriculumMilestone> milestones = new ArrayList<>();

    public static LearningCurriculum create(
            Long learnerId,
            Long targetJobId,
            String targetJobTitle,
            Instant generatedAt,
            String recommendationSource,
            String modelStatus,
            String modelVersion
    ) {
        if (learnerId == null || learnerId <= 0 || targetJobId == null || targetJobId <= 0) {
            throw new IllegalArgumentException("Learner and target profession identifiers must be positive");
        }
        if (targetJobTitle == null || targetJobTitle.isBlank()) {
            throw new IllegalArgumentException("A curriculum requires the title of its target profession");
        }
        if (generatedAt == null || isBlank(recommendationSource) || isBlank(modelStatus) || isBlank(modelVersion)) {
            throw new IllegalArgumentException("A curriculum requires generation details");
        }

        LearningCurriculum curriculum = new LearningCurriculum();
        curriculum.learnerId = learnerId;
        curriculum.targetJobId = targetJobId;
        curriculum.targetJobTitle = targetJobTitle.trim();
        curriculum.status = CurriculumStatus.ACTIVE;
        curriculum.generatedAt = generatedAt;
        curriculum.recommendationSource = recommendationSource.trim();
        curriculum.modelStatus = modelStatus.trim();
        curriculum.modelVersion = modelVersion.trim();
        return curriculum;
    }

    public List<CurriculumMilestone> getMilestones() {
        return List.copyOf(milestones);
    }

    public void addMilestone(CurriculumMilestone milestone) {
        if (milestone == null) {
            throw new IllegalArgumentException("A curriculum milestone is required");
        }
        milestones.add(milestone);
        milestone.attachTo(this);
    }

    public void supersede() {
        if (status != CurriculumStatus.ACTIVE) {
            throw new IllegalStateException("Only an active curriculum can be superseded");
        }
        status = CurriculumStatus.SUPERSEDED;
    }

    public Optional<CurriculumMilestone> findMilestone(Long milestoneId) {
        return milestones.stream()
                .filter(milestone -> milestone.getId() != null && milestone.getId().equals(milestoneId))
                .findFirst();
    }

    public boolean isActive() {
        return status == CurriculumStatus.ACTIVE;
    }

    public int getCompletedMilestoneCount() {
        return (int) milestones.stream().filter(CurriculumMilestone::isCompleted).count();
    }

    public int getTotalMilestoneCount() {
        return milestones.size();
    }

    public int getProgressPercentage() {
        if (milestones.isEmpty()) {
            return 0;
        }
        int percentage = Math.round(getCompletedMilestoneCount() * 100f / milestones.size());
        return Math.min(100, Math.max(0, percentage));
    }

    public boolean isFullyCompleted() {
        return !milestones.isEmpty() && getCompletedMilestoneCount() == milestones.size();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
