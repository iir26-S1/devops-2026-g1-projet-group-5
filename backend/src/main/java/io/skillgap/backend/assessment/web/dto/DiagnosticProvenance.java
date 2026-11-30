package io.skillgap.backend.assessment.web.dto;

import io.skillgap.backend.assessment.domain.ModelStatus;
import io.skillgap.backend.assessment.domain.RecommendationSource;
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
