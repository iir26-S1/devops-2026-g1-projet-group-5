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
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "assessment_questions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @Column(nullable = false, length = 4000)
    private String prompt;

    @Column(nullable = false)
    private int difficulty;

    @ElementCollection
    @CollectionTable(name = "assessment_question_options", joinColumns = @JoinColumn(name = "question_id"))
    @OrderColumn(name = "option_index")
    @Column(name = "option_text", nullable = false, length = 1000)
    private List<String> options = new ArrayList<>();

    @Column(nullable = false)
    private int correctOptionIndex;

    @Column(nullable = false, length = 4000)
    private String explanation;

    public Question(Skill skill, String prompt, int difficulty, List<String> options,
                    int correctOptionIndex, String explanation) {
        update(skill, prompt, difficulty, options, correctOptionIndex, explanation);
    }

    public void update(Skill skill, String prompt, int difficulty, List<String> options,
                       int correctOptionIndex, String explanation) {
        this.skill = skill;
        this.prompt = prompt;
        this.difficulty = difficulty;
        this.options.clear();
        this.options.addAll(options);
        this.correctOptionIndex = correctOptionIndex;
        this.explanation = explanation;
    }
}
