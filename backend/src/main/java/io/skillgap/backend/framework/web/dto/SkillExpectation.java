package io.skillgap.backend.framework.web.dto;

public record SkillExpectation(
    Long skillId,
    String name,
    int targetLevel
) {
}
