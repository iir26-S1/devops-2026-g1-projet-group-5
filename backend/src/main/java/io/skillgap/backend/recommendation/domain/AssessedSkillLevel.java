package io.skillgap.backend.recommendation.domain;

public record AssessedSkillLevel(long skillId, int currentLevel, int targetLevel) {

    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 5;

    public AssessedSkillLevel {
        if (skillId < 1) {
            throw new IllegalArgumentException("skillId must be positive, got " + skillId);
        }
        if (currentLevel < MIN_LEVEL || currentLevel > MAX_LEVEL) {
            throw new IllegalArgumentException(
                    "currentLevel must be between " + MIN_LEVEL + " and " + MAX_LEVEL + ", got " + currentLevel);
        }
        if (targetLevel < MIN_LEVEL || targetLevel > MAX_LEVEL) {
            throw new IllegalArgumentException(
                    "targetLevel must be between " + MIN_LEVEL + " and " + MAX_LEVEL + ", got " + targetLevel);
        }
    }
}
