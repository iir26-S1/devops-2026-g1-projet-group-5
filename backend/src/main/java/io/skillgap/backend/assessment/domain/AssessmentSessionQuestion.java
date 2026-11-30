package io.skillgap.backend.assessment.domain;

import io.skillgap.backend.framework.domain.Skill;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(
    name = "assessment_session_questions",
    uniqueConstraints = @UniqueConstraint(columnNames = {"session_id", "source_question_id"})
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AssessmentSessionQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private AssessmentSession session;

    @Column(name = "source_question_id", nullable = false)
    private Long questionId;

    @Column(name = "skill_id", nullable = false)
    private Long skillId;

    @Column(name = "skill_name", nullable = false, length = 200)
    private String skillName;

    @Column(name = "target_level", nullable = false)
    private int targetLevel;

    @Column(nullable = false)
    private int difficulty;

    @Column(nullable = false, length = 4000)
    private String prompt;

    @Column(nullable = false, length = 4000)
    private String explanation;

    @ElementCollection
    @CollectionTable(
        name = "assessment_session_question_options",
        joinColumns = @JoinColumn(name = "session_question_id")
    )
    @OrderColumn(name = "option_index")
    @Column(name = "option_text", nullable = false, length = 1000)
    @BatchSize(size = 32)
    @Getter(AccessLevel.NONE)
    private List<String> options = new ArrayList<>();

    @ElementCollection
    @CollectionTable(
        name = "assessment_session_question_keys",
        joinColumns = @JoinColumn(name = "session_question_id")
    )
    @Column(name = "option_index", nullable = false)
    @BatchSize(size = 32)
    @Getter(AccessLevel.NONE)
    private List<Integer> correctOptionIndexes = new ArrayList<>();

    @ElementCollection
    @CollectionTable(
        name = "assessment_session_answers",
        joinColumns = @JoinColumn(name = "session_question_id")
    )
    @OrderColumn(name = "answer_order")
    @Column(name = "option_index", nullable = false)
    @BatchSize(size = 32)
    @Getter(AccessLevel.NONE)
    private List<Integer> selectedOptionIndexes = new ArrayList<>();

    public AssessmentSessionQuestion(
            AssessmentSession session,
            Question question,
            int targetLevel
    ) {
        if (session == null || question == null || targetLevel < 1 || targetLevel > 5) {
            throw new IllegalArgumentException("Assessment question snapshot details are invalid");
        }
        Skill skill = question.getSkill();
        this.session = session;
        this.questionId = question.getId();
        this.skillId = skill.getId();
        this.skillName = skill.getName();
        this.targetLevel = targetLevel;
        this.difficulty = question.getDifficulty();
        this.prompt = question.getPrompt();
        this.explanation = question.getExplanation();
        this.options.addAll(question.getOptions());
        this.correctOptionIndexes.addAll(question.getCorrectOptionIndexes());
    }

    public List<String> getOptions() {
        return List.copyOf(options);
    }

    public List<Integer> getCorrectOptionIndexes() {
        return correctOptionIndexes.stream().sorted().toList();
    }

    public List<Integer> getSelectedOptionIndexes() {
        return List.copyOf(selectedOptionIndexes);
    }

    public boolean isAnswered() {
        return !selectedOptionIndexes.isEmpty();
    }

    public boolean isCorrect() {
        return isAnswered()
                && new HashSet<>(selectedOptionIndexes).equals(new HashSet<>(correctOptionIndexes));
    }

    public void selectOptions(List<Integer> optionIndexes) {
        if (optionIndexes == null || optionIndexes.stream().anyMatch(index ->
                index == null || index < 0 || index >= options.size())) {
            throw new IllegalArgumentException("Selected option is not part of this question");
        }
        if (new HashSet<>(optionIndexes).size() != optionIndexes.size()) {
            throw new IllegalArgumentException("Selected options must be distinct");
        }
        selectedOptionIndexes.clear();
        selectedOptionIndexes.addAll(optionIndexes.stream().sorted().toList());
    }
}
