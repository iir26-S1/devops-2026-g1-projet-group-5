package io.skillgap.backend.assessment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RecommendationProvenance {

    @Column(name = "recommendation_id", length = 100)
    private String recommendationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "recommendation_source", length = 20)
    private RecommendationSource recommendationSource;

    @Enumerated(EnumType.STRING)
    @Column(name = "model_status", length = 20)
    private ModelStatus modelStatus;

    @Column(name = "model_version", length = 100)
    private String modelVersion;

    @Column(name = "confidence_score", precision = 5, scale = 4)
    private BigDecimal confidenceScore;

    @Column(name = "provenance_summary", length = 1000)
    private String summary;

    public static RecommendationProvenance create(
            String recommendationId,
            RecommendationSource recommendationSource,
            ModelStatus modelStatus,
            String modelVersion,
            BigDecimal confidenceScore,
            String summary
    ) {
        if (recommendationSource == null || modelStatus == null) {
            throw new IllegalArgumentException("Recommendation source and model status are required");
        }
        if (confidenceScore != null
                && (confidenceScore.compareTo(BigDecimal.ZERO) < 0
                || confidenceScore.compareTo(BigDecimal.ONE) > 0)) {
            throw new IllegalArgumentException("Recommendation confidence score must be between 0 and 1");
        }

        RecommendationProvenance provenance = new RecommendationProvenance();
        provenance.recommendationId = normalize(recommendationId);
        provenance.recommendationSource = recommendationSource;
        provenance.modelStatus = modelStatus;
        provenance.modelVersion = normalize(modelVersion);
        provenance.confidenceScore = confidenceScore;
        provenance.summary = normalize(summary);
        return provenance;
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
