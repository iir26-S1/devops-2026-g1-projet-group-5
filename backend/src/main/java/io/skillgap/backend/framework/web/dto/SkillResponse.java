package io.skillgap.backend.framework.web.dto;

public record SkillResponse(
    Long id,
    String name,
    String category,
    String description,
    boolean active
) {
}
