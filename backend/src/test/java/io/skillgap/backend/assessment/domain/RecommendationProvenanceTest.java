package io.skillgap.backend.assessment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class RecommendationProvenanceTest {

    @Test
    void create_withValidMetadata_shouldNormalizeOptionalText() {
        RecommendationProvenance provenance = RecommendationProvenance.create(
                " R-593 ",
                RecommendationSource.ML_MODEL,
                ModelStatus.ONLINE,
                " recommender-1.1.0 ",
                new BigDecimal("0.8600"),
                " Ranked by prerequisite order. "
        );

        assertThat(provenance.getRecommendationId()).isEqualTo("R-593");
        assertThat(provenance.getModelVersion()).isEqualTo("recommender-1.1.0");
        assertThat(provenance.getConfidenceScore()).isEqualByComparingTo("0.8600");
        assertThat(provenance.getSummary()).isEqualTo("Ranked by prerequisite order.");
    }

    @Test
    void create_withOutOfRangeConfidence_shouldFailFast() {
        assertThatThrownBy(() -> RecommendationProvenance.create(
                null,
                RecommendationSource.ML_MODEL,
                ModelStatus.ONLINE,
                null,
                new BigDecimal("1.0001"),
                null
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Recommendation confidence score must be between 0 and 1");
    }

    @Test
    void create_withoutRequiredSource_shouldFailFast() {
        assertThatThrownBy(() -> RecommendationProvenance.create(
                null,
                null,
                ModelStatus.ONLINE,
                null,
                null,
                null
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Recommendation source and model status are required");
    }
}
