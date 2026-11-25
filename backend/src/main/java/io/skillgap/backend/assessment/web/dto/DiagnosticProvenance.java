package io.skillgap.backend.assessment.web.dto;

import java.math.BigDecimal;

public record DiagnosticProvenance(
        String recommendationId,
        RecommendationSource recommendationSource,
        ModelStatus modelStatus,
        String modelVersion,
        BigDecimal confidenceScore,
        String summary
) {
}
