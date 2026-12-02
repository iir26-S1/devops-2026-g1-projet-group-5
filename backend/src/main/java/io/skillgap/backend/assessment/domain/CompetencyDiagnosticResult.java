package io.skillgap.backend.assessment.domain;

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
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
    name = "assessment_competency_results",
    uniqueConstraints = @UniqueConstraint(columnNames = {"report_id", "skill_id"})
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CompetencyDiagnosticResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "report_id", nullable = false)
    private AssessmentDiagnosticReport report;

    @Column(name = "skill_id", nullable = false)
    private Long skillId;

    @Column(name = "skill_name", nullable = false, length = 200)
    private String skillName;

    @Column(name = "current_level", nullable = false)
    private int currentLevel;

    @Column(name = "target_level", nullable = false)
    private int targetLevel;

    @Column(nullable = false)
    private int gap;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DiagnosticGapSeverity severity;

    @Column(nullable = false, length = 2000)
    private String rationale;

    static CompetencyDiagnosticResult create(
            AssessmentDiagnosticReport report,
            ScoredCompetency competency
    ) {
        CompetencyDiagnosticResult result = new CompetencyDiagnosticResult();
        result.report = report;
        result.skillId = competency.skillId();
        result.skillName = competency.skillName().trim();
        result.currentLevel = competency.currentLevel();
        result.targetLevel = competency.targetLevel();
        result.gap = competency.gap();
        result.severity = competency.severity();
        result.rationale = competency.rationale().trim();
        return result;
    }
}
