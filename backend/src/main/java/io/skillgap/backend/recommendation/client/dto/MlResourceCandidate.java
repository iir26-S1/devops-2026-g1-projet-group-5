package io.skillgap.backend.recommendation.client.dto;

import java.util.List;

public record MlResourceCandidate(
        Long resourceId,
        String title,
        String provider,
        String url,
        String description,
        String type,
        String difficulty,
        String language,
        String accessType,
        int estimatedHours,
        List<MlCandidateSkill> skills
) {
}
