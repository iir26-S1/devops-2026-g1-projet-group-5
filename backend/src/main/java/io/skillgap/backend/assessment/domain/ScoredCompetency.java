package io.skillgap.backend.assessment.domain;

public record ScoredCompetency(
        Long skillId,
        String skillName,
        int currentLevel,
        int targetLevel,
        int gap,
        DiagnosticGapSeverity severity,
        String rationale
) {
    public ScoredCompetency {
        if (skillId == null || skillId <= 0) {
            throw new IllegalArgumentException("Skill identifier must be positive");
        }
        if (skillName == null || skillName.isBlank()) {
            throw new IllegalArgumentException("Skill name is required");
        }
        MasteryLevel.fromValue(currentLevel);
        MasteryLevel.fromValue(targetLevel);
        if (gap != currentLevel - targetLevel) {
            throw new IllegalArgumentException("Gap must equal current level minus target level");
        }
        if (severity != DiagnosticGapSeverity.fromDelta(gap)) {
            throw new IllegalArgumentException("Severity does not match the competency gap");
        }
        if (rationale == null || rationale.isBlank()) {
            throw new IllegalArgumentException("Diagnostic rationale is required");
        }
    }
}
