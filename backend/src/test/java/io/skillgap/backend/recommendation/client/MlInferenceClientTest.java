package io.skillgap.backend.recommendation.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import io.skillgap.backend.recommendation.client.dto.MlCandidateSkill;
import io.skillgap.backend.recommendation.client.dto.MlGapPredictionRequest;
import io.skillgap.backend.recommendation.client.dto.MlGapPredictionResponse;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathRequest;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathResponse;
import io.skillgap.backend.recommendation.client.dto.MlPriorityGap;
import io.skillgap.backend.recommendation.client.dto.MlResourceCandidate;
import io.skillgap.backend.recommendation.client.dto.MlSkillAssessment;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class MlInferenceClientTest {

    private static final String BASE_URL = "http://ml-test:8000/api/v1";

    private MockRestServiceServer server;
    private MlInferenceClient client;

    @BeforeEach
    void setUp() {
        MlServiceProperties properties = new MlServiceProperties(
                BASE_URL,
                Duration.ofSeconds(1),
                Duration.ofSeconds(2)
        );
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new MlInferenceClient(properties, builder);
    }

    @Test
    void predictGapsCallsTheDocumentedMlPath() {
        server.expect(requestTo(BASE_URL + "/predict-gaps"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andRespond(withSuccess("""
                    {
                      "learnerId": 4,
                      "targetJobId": 1,
                      "overallReadinessIndex": 0.5,
                      "priorityGaps": [
                        {"skillId": 5, "skillName": "Kubernetes", "currentLevel": 1,
                         "targetLevel": 4, "deficit": 3, "severity": "CRITICAL", "gapScore": 0.75}
                      ]
                    }
                    """, MediaType.APPLICATION_JSON));

        MlGapPredictionResponse response = client.predictGaps(new MlGapPredictionRequest(
                4L,
                1L,
                List.of(new MlSkillAssessment(5L, "Kubernetes", 1, 4))
        ));

        server.verify();
        assertThat(response.overallReadinessIndex()).isEqualTo(0.5);
        assertThat(response.priorityGaps()).hasSize(1);
        assertThat(response.priorityGaps().get(0).severity()).isEqualTo("CRITICAL");
    }

    @Test
    void recommendLearningPathCallsTheDocumentedMlPathAndParsesProvenance() {
        server.expect(requestTo(BASE_URL + "/recommend-learning-path"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andRespond(withSuccess("""
                    {
                      "learnerId": 4,
                      "targetJobId": 1,
                      "recommendationSource": "ML_MODEL",
                      "modelStatus": "ONLINE",
                      "modelVersion": "content-tfidf-1.1.0",
                      "modelArtifactFingerprint": "abc123",
                      "generatedAt": "2026-11-15T10:00:00Z",
                      "recommendations": [
                        {"resourceId": 2, "title": "Kubernetes Basics", "provider": "CNCF",
                         "url": "https://kubernetes.io/docs/tutorials/kubernetes-basics/",
                         "resourceType": "DOCUMENTATION", "difficulty": "BEGINNER",
                         "language": "en", "accessType": "FREE", "targetSkillId": 5,
                         "targetSkillName": "Kubernetes", "estimatedHours": 4,
                         "relevanceScore": 1.0, "confidenceScore": 0.8875,
                         "justification": "Targets Kubernetes"}
                      ]
                    }
                    """, MediaType.APPLICATION_JSON));

        MlLearningPathResponse response = client.recommendLearningPath(new MlLearningPathRequest(
                4L,
                1L,
                List.of(new MlPriorityGap(5L, "Kubernetes", 1, 4, 3, "CRITICAL", 0.75)),
                List.of(new MlResourceCandidate(
                        2L, "Kubernetes Basics", "CNCF", "https://kubernetes.io/", null,
                        "DOCUMENTATION", "BEGINNER", "en", "FREE", 4,
                        List.of(new MlCandidateSkill(5L, "Kubernetes")))),
                5
        ));

        server.verify();
        assertThat(response.recommendationSource()).isEqualTo("ML_MODEL");
        assertThat(response.modelStatus()).isEqualTo("ONLINE");
        assertThat(response.modelVersion()).isEqualTo("content-tfidf-1.1.0");
        assertThat(response.recommendations()).hasSize(1);
        assertThat(response.recommendations().get(0).estimatedHours()).isEqualTo(4);
        assertThat(response.recommendations().get(0).confidenceScore()).isEqualTo(0.8875);
        assertThat(response.recommendations().get(0).provider()).isEqualTo("CNCF");
        assertThat(response.recommendations().get(0).difficulty()).isEqualTo("BEGINNER");
        assertThat(response.recommendations().get(0).targetSkillId()).isEqualTo(5L);
    }

    @Test
    void mlErrorStatusIsTranslatedIntoUnavailableException() {
        server.expect(requestTo(BASE_URL + "/predict-gaps"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> client.predictGaps(new MlGapPredictionRequest(
                4L, 1L, List.of(new MlSkillAssessment(5L, "Kubernetes", 1, 4)))))
                .isInstanceOf(MlServiceUnavailableException.class);
    }
}