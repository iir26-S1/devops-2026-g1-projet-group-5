package io.skillgap.backend.framework.web.dto;

public record JobResponse(
    Long id,
    String title,
    String description,
    String category,
    boolean active
) {
}
