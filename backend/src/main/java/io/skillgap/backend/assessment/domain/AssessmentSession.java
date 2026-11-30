package io.skillgap.backend.assessment.domain;

import io.skillgap.backend.assessment.service.AssessmentUnavailableException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "assessment_sessions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AssessmentSession {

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
    private AssessmentSessionStatus status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "last_updated_at", nullable = false)
    private Instant lastUpdatedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "question_budget", nullable = false)
    private int questionBudget;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderColumn(name = "question_order")
    @Getter(AccessLevel.NONE)
    private List<AssessmentSessionQuestion> questions = new ArrayList<>();

    public static AssessmentSession create(
            Long learnerId,
            Long targetJobId,
            String targetJobTitle,
            Instant startedAt,
            int questionBudget
    ) {
        if (learnerId == null || learnerId <= 0 || targetJobId == null || targetJobId <= 0) {
            throw new IllegalArgumentException("Learner and target profession identifiers must be positive");
        }
        if (targetJobTitle == null || targetJobTitle.isBlank() || startedAt == null || questionBudget <= 0) {
            throw new IllegalArgumentException("Assessment session details are invalid");
        }

        AssessmentSession session = new AssessmentSession();
        session.learnerId = learnerId;
        session.targetJobId = targetJobId;
        session.targetJobTitle = targetJobTitle.trim();
        session.status = AssessmentSessionStatus.IN_PROGRESS;
        session.startedAt = startedAt;
        session.lastUpdatedAt = startedAt;
        session.questionBudget = questionBudget;
        return session;
    }

    public void addQuestion(AssessmentSessionQuestion question) {
        if (question == null || status != AssessmentSessionStatus.IN_PROGRESS) {
            throw new IllegalArgumentException("Questions can only be added to an in-progress assessment");
        }
        questions.add(question);
    }

    public List<AssessmentSessionQuestion> getQuestions() {
        return List.copyOf(questions);
    }

    public int getAnsweredQuestionCount() {
        return (int) questions.stream().filter(AssessmentSessionQuestion::isAnswered).count();
    }

    public void saveAnswer(Long questionId, List<Integer> selectedOptionIndexes, Instant savedAt) {
        ensureInProgress();
        AssessmentSessionQuestion question = questions.stream()
                .filter(item -> item.getQuestionId().equals(questionId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Question does not belong to this assessment session"));
        question.selectOptions(selectedOptionIndexes);
        lastUpdatedAt = savedAt;
    }

    public void complete(Instant completedAt) {
        ensureInProgress();
        if (getAnsweredQuestionCount() != questionBudget) {
            throw new IllegalArgumentException("Every assessment question must be answered before submission");
        }
        status = AssessmentSessionStatus.COMPLETED;
        this.completedAt = completedAt;
        lastUpdatedAt = completedAt;
    }

    private void ensureInProgress() {
        if (status != AssessmentSessionStatus.IN_PROGRESS) {
            throw new AssessmentUnavailableException("This assessment session has already been submitted");
        }
    }
}
