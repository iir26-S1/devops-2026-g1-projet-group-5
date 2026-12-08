package io.skillgap.backend.learningpath.domain;

import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "curriculum_milestones")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CurriculumMilestone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "curriculum_id", nullable = false)
    @Getter(AccessLevel.NONE)
    private LearningCurriculum curriculum;

    @Column(name = "position", nullable = false)
    private int position;

    @Column(name = "resource_id", nullable = false)
    private Long resourceId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 120)
    private String provider;

    @Column(name = "resource_url", nullable = false, length = 2048)
    private String resourceUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "access_badge", nullable = false, length = 20)
    private MilestoneAccessBadge accessBadge;

    @Column(name = "estimated_hours", nullable = false)
    private int estimatedHours;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResourceDifficulty difficulty;

    @Column(name = "target_skill_id", nullable = false)
    private Long targetSkillId;

    @Column(name = "target_skill_name", nullable = false, length = 120)
    private String targetSkillName;

    @Column(name = "observed_level")
    private Integer observedLevel;

    @Column(name = "target_level", nullable = false)
    private int targetLevel;

    @Column(nullable = false)
    private boolean completed;

    @Column(name = "completed_at")
    private Instant completedAt;

    public static CurriculumMilestone create(
            int position,
            Long resourceId,
            String title,
            String provider,
            String resourceUrl,
            MilestoneAccessBadge accessBadge,
            int estimatedHours,
            ResourceDifficulty difficulty,
            Long targetSkillId,
            String targetSkillName,
            Integer observedLevel,
            int targetLevel,
            boolean completed,
            Instant completedAt
    ) {
        if (position < 1) {
            throw new IllegalArgumentException("A milestone position starts at 1, got " + position);
        }
        if (resourceId == null || resourceId <= 0) {
            throw new IllegalArgumentException("A milestone requires a catalog learning resource");
        }
        if (targetSkillId == null || targetSkillId <= 0) {
            throw new IllegalArgumentException("A milestone requires a target competency");
        }
        if (isBlank(title) || isBlank(provider) || isBlank(targetSkillName)) {
            throw new IllegalArgumentException("A milestone requires a title, a provider and a competency name");
        }
        if (estimatedHours <= 0) {
            throw new IllegalArgumentException("A milestone requires a positive estimated duration");
        }
        if (observedLevel != null && (observedLevel < 1 || observedLevel > 5)) {
            throw new IllegalArgumentException("observedLevel must be between 1 and 5, got " + observedLevel);
        }
        if (targetLevel < 1 || targetLevel > 5) {
            throw new IllegalArgumentException("targetLevel must be between 1 and 5, got " + targetLevel);
        }

        CurriculumMilestone milestone = new CurriculumMilestone();
        milestone.position = position;
        milestone.resourceId = resourceId;
        milestone.title = title.trim();
        milestone.provider = provider.trim();
        milestone.resourceUrl = requireValidUrl(resourceUrl);
        milestone.accessBadge = Objects.requireNonNull(accessBadge, "A milestone requires an access badge");
        milestone.estimatedHours = estimatedHours;
        milestone.difficulty = Objects.requireNonNull(difficulty, "A milestone requires a difficulty level");
        milestone.targetSkillId = targetSkillId;
        milestone.targetSkillName = targetSkillName.trim();
        milestone.observedLevel = observedLevel;
        milestone.targetLevel = targetLevel;
        milestone.completed = completed;
        milestone.completedAt = completed ? completedAt : null;
        return milestone;
    }

    void attachTo(LearningCurriculum curriculum) {
        this.curriculum = curriculum;
    }

    public LearningCurriculum getCurriculum() {
        return curriculum;
    }

    public void recordCompletion(boolean completed, Instant recordedAt) {
        this.completed = completed;
        this.completedAt = completed ? Objects.requireNonNull(recordedAt, "A completion instant is required") : null;
    }

    private static String requireValidUrl(String resourceUrl) {
        if (isBlank(resourceUrl)) {
            throw new IllegalArgumentException("A milestone requires an external course link");
        }
        try {
            URI uri = new URI(resourceUrl.trim());
            if (uri.getScheme() == null || uri.getHost() == null) {
                throw new IllegalArgumentException("A milestone link must be an absolute URL: " + resourceUrl);
            }
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("A milestone link must be an absolute URL: " + resourceUrl, exception);
        }
        return resourceUrl.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
