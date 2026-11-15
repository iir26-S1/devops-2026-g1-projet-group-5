package io.skillgap.backend.recommendation.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import io.skillgap.backend.recommendation.client.dto.MlGapPredictionResponse;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathResponse;
import io.skillgap.backend.recommendation.client.dto.MlModuleRecommendation;
import io.skillgap.backend.recommendation.client.dto.MlPriorityGap;
import io.skillgap.backend.recommendation.web.dto.LearningPathResponse;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class RecommendationMapperTest {

    private final RecommendationMapper mapper = Mappers.getMapper(RecommendationMapper.class);

    @Test
    void mapsProvenanceAndGapSeverityOntoEachModule() {
        MlGapPredictionResponse prediction = new MlGapPredictionResponse(
                7L,
                3L,
                0.4,
                List.of(
                        new MlPriorityGap(10L, "Kubernetes", 1, 5, 4, "CRITICAL", 1.0),
                        new MlPriorityGap(11L, "Terraform", 3, 4, 1, "MODERATE", 0.25)
                )
        );
        MlLearningPathResponse path = new MlLearningPathResponse(
                7L,
                3L,
                "ML_MODEL",
                "ONLINE",
                "content-tfidf-1.1.0",
                "f".repeat(64),
                Instant.parse("2026-11-15T12:00:00Z"),
                List.of(
                        new MlModuleRecommendation(
                                1L, "K8s", "CNCF", "https://example.org/k8s", "DOCUMENTATION",
                                "BEGINNER", "en", "FREE", 10L, "Kubernetes", 4, 1.0, 1.0, "reason"
                        ),
                        new MlModuleRecommendation(
                                2L, "TF", "HashiCorp", "https://example.org/tf", "COURSE",
                                "INTERMEDIATE", "en", "FREE", 11L, "Terraform", 8, 1.0, 0.7, "reason"
                        )
                )
        );

        LearningPathResponse response = mapper.toResponse(3L, prediction, path);

        assertThat(response.targetJobId()).isEqualTo(3L);
        assertThat(response.recommendationSource()).isEqualTo("ML_MODEL");
        assertThat(response.modelStatus()).isEqualTo("ONLINE");
        assertThat(response.modelVersion()).isEqualTo("content-tfidf-1.1.0");
        assertThat(response.overallReadinessIndex()).isEqualTo(0.4);
        assertThat(response.gaps()).hasSize(2);
        assertThat(response.recommendations())
                .extracting("gapSeverity")
                .containsExactly("CRITICAL", "MODERATE");
        assertThat(response.recommendations().get(0).confidenceScore()).isEqualTo(1.0);
        assertThat(response.confidenceScore()).isEqualTo(1.0);
    }

    @Test
    void responseLevelConfidenceIsTheHighestModuleConfidence() {
        MlGapPredictionResponse prediction = new MlGapPredictionResponse(
                7L,
                3L,
                0.4,
                List.of(new MlPriorityGap(10L, "Kubernetes", 1, 5, 4, "CRITICAL", 1.0))
        );
        MlLearningPathResponse path = new MlLearningPathResponse(
                7L, 3L, "ML_MODEL", "ONLINE", "content-tfidf-1.1.0", "f".repeat(64),
                Instant.now(),
                List.of(
                        new MlModuleRecommendation(
                                1L, "K8s", "CNCF", "https://example.org/k8s", "DOCUMENTATION",
                                "BEGINNER", "en", "FREE", 10L, "Kubernetes", 4, 1.0, 0.8875, "reason"
                        ),
                        new MlModuleRecommendation(
                                2L, "K8s advanced", "CNCF", "https://example.org/k8s2", "COURSE",
                                "ADVANCED", "en", "FREE", 10L, "Kubernetes", 8, 1.0, 0.55, "reason"
                        )
                )
        );

        assertThat(mapper.toResponse(3L, prediction, path).confidenceScore()).isEqualTo(0.8875);
    }

    @Test
    void emptyMlCollectionsMapToEmptyLists() {
        MlGapPredictionResponse prediction = new MlGapPredictionResponse(7L, 3L, 1.0, List.of());
        MlLearningPathResponse path = new MlLearningPathResponse(
                7L, 3L, "ML_MODEL", "ONLINE", "", "", Instant.now(), List.of());

        LearningPathResponse response = mapper.toResponse(3L, prediction, path);

        assertThat(response.gaps()).isEmpty();
        assertThat(response.recommendations()).isEmpty();
    }
}