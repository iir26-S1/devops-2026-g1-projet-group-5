package io.skillgap.backend.recommendation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import io.skillgap.backend.catalog.domain.ResourceAccessType;
import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import io.skillgap.backend.catalog.domain.ResourceType;
import io.skillgap.backend.recommendation.client.MlInferenceClient;
import io.skillgap.backend.recommendation.client.MlServiceProperties;
import io.skillgap.backend.recommendation.client.MlServiceUnavailableException;
import io.skillgap.backend.recommendation.client.dto.MlCandidateSkill;
import io.skillgap.backend.recommendation.client.dto.MlResourceCandidate;
import io.skillgap.backend.recommendation.client.dto.MlSkillAssessment;
import io.skillgap.backend.recommendation.mapper.RecommendationMapper;
import io.skillgap.backend.recommendation.web.dto.LearningPathResponse;
import io.skillgap.backend.recommendation.web.dto.RecommendationRequest;
import io.skillgap.backend.recommendation.web.dto.SkillAssessmentInput;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Verifies the orchestration sequence with the real ML client: the backend calls
 * /predict-gaps, then /recommend-learning-path carrying the catalog snapshot.
 * Only the ML HTTP transport is stubbed.
 */
class RecommendationOrchestrationTest {

    private static final String BASE_URL = "http://ml-test:8000/api/v1";

    private MockRestServiceServer server;
    private LearningRecommendationService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        MlInferenceClient client = new MlInferenceClient(
                new MlServiceProperties(BASE_URL, Duration.ofSeconds(1), Duration.ofSeconds(2)),
                builder
        );

        RecommendationInputAssembler assembler = mock(RecommendationInputAssembler.class);
        when(assembler.assemble(anyLong(), any())).thenReturn(
                new RecommendationInputAssembler.RecommendationInputs(
                        1L,
                        List.of(new MlSkillAssessment(5L, "Kubernetes", 1, 4)),
                        Map.of(5L, "Kubernetes"),
                        List.of(new MlResourceCandidate(
                                2L,
                                "Kubernetes Basics",
                                "Cloud Native Computing Foundation",
                                "https://kubernetes.io/docs/tutorials/kubernetes-basics/",
                                "Interactive tutorial",
                                ResourceType.DOCUMENTATION.name(),
                                ResourceDifficulty.BEGINNER.name(),
                                "en",
                                ResourceAccessType.FREE.name(),
                                4,
                                List.of(new MlCandidateSkill(5L, "Kubernetes"))
                        ))
                )
        );

        RecommendationMapper mapper = Mappers.getMapper(RecommendationMapper.class);
        service = new LearningRecommendationService(assembler, client, mapper);
    }

    @Test
    void callsPredictGapsThenRecommendLearningPathInOrder() {
        server.expect(requestTo(BASE_URL + "/predict-gaps"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                    {"learnerId":4,"targetJobId":1,"overallReadinessIndex":0.25,
                     "priorityGaps":[{"skillId":5,"skillName":"Kubernetes","currentLevel":1,
                      "targetLevel":4,"deficit":3,"severity":"CRITICAL","gapScore":0.75}]}
                    """, MediaType.APPLICATION_JSON));

        server.expect(requestTo(BASE_URL + "/recommend-learning-path"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(request -> {
                    String body = ((org.springframework.mock.http.client.MockClientHttpRequest) request)
                            .getBodyAsString();
                    assertThat(body).contains("\"resourceCandidates\"");
                    assertThat(body).contains("Kubernetes Basics");
                    assertThat(body).contains("\"priorityGaps\"");
                    assertThat(body).contains("\"maxRecommendations\":3");
                })
                .andRespond(withSuccess("""
                    {"learnerId":4,"targetJobId":1,"recommendationSource":"ML_MODEL",
                     "modelStatus":"ONLINE","modelVersion":"content-tfidf-1.1.0",
                     "modelArtifactFingerprint":"abc","generatedAt":"2026-11-15T10:00:00Z",
                     "recommendations":[{"resourceId":2,"title":"Kubernetes Basics",
                      "provider":"Cloud Native Computing Foundation",
                      "url":"https://kubernetes.io/docs/tutorials/kubernetes-basics/",
                      "resourceType":"DOCUMENTATION","difficulty":"BEGINNER","language":"en",
                      "accessType":"FREE","targetSkillId":5,"targetSkillName":"Kubernetes",
                      "estimatedHours":4,"relevanceScore":1.0,"confidenceScore":0.8875,
                      "justification":"Targets Kubernetes"}]}
                    """, MediaType.APPLICATION_JSON));

        LearningPathResponse response = service.recommend(
                4L,
                1L,
                new RecommendationRequest(List.of(new SkillAssessmentInput(5L, 1)), 3)
        );

        server.verify();
        assertThat(response.recommendationSource()).isEqualTo("ML_MODEL");
        assertThat(response.modelStatus()).isEqualTo("ONLINE");
        assertThat(response.modelVersion()).isEqualTo("content-tfidf-1.1.0");
        assertThat(response.confidenceScore()).isEqualTo(0.8875);
        assertThat(response.recommendations()).hasSize(1);
        assertThat(response.recommendations().get(0).estimatedHours()).isEqualTo(4);
        assertThat(response.recommendations().get(0).provider())
                .isEqualTo("Cloud Native Computing Foundation");
        assertThat(response.recommendations().get(0).difficulty())
                .isEqualTo(ResourceDifficulty.BEGINNER);
        assertThat(response.recommendations().get(0).targetSkillId()).isEqualTo(5L);
    }

    @Test
    void stopsBeforeRecommendationWhenGapPredictionFails() {
        server.expect(requestTo(BASE_URL + "/predict-gaps")).andRespond(withServerError());

        assertThatThrownBy(() -> service.recommend(
                4L,
                1L,
                new RecommendationRequest(List.of(new SkillAssessmentInput(5L, 1)), 3)
        )).isInstanceOf(MlServiceUnavailableException.class);

        server.verify();
    }
}