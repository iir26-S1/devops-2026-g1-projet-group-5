package io.skillgap.backend.framework.web.dto;

import java.util.List;

public record JobDetailResponse(
    Long id,
    String title,
    String description,
    String category,
    boolean active,
    List<SkillExpectation> skills
) {
}

