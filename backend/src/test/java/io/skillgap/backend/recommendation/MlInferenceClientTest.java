package io.skillgap.backend.recommendation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import io.skillgap.backend.recommendation.client.MlInferenceClient;
import io.skillgap.backend.recommendation.client.MlRequestRejectedException;
import io.skillgap.backend.recommendation.client.MlServiceProperties;
import io.skillgap.backend.recommendation.client.MlServiceUnavailableException;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathRequest;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathResponse;
import io.skillgap.backend.recommendation.client.dto.MlPrioritySkillLevel;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.test.web.client.MockRestServiceServer;

class MlInferenceClientTest {

    private static final String BASE_URL = "http://ml.test/api/v1";

    private MockRestServiceServer server;
    private MlInferenceClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        MlServiceProperties properties = new MlServiceProperties(
                BASE_URL, Duration.ofSeconds(2), Duration.ofSeconds(5));
        client = new MlInferenceClient(builder, properties);
    }

    private MlLearningPathRequest sampleRequest() {
        return new MlLearningPathRequest(
                7,
                List.of(new MlPrioritySkillLevel(1, "Docker", 2, 4)),
                List.of("Linux Administration", "Git & Testing"),
                3);
    }

    @Test
    void postsToRecommendationEndpointAndDeserializes() {
        server.expect(requestTo(BASE_URL + "/recommend-learning-path"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {
                          "learnerId": 7,
                          "recommendationSource": "ML_MODEL",
                          "modelStatus": "ONLINE",
                          "modelVersion": "sha256:abc123def456",
                          "recommendations": []
                        }
                        """, MediaType.APPLICATION_JSON));

        MlLearningPathResponse response = client.recommendLearningPath(sampleRequest());

        assertThat(response.modelStatus()).isEqualTo("ONLINE");
        assertThat(response.modelVersion()).isEqualTo("sha256:abc123def456");
        server.verify();
    }

    @Test
    void unprocessableEntityBecomesRequestRejected() {
        server.expect(requestTo(BASE_URL + "/recommend-learning-path"))
                .andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"detail\":\"learnerSkills is required\"}"));

        assertThatThrownBy(() -> client.recommendLearningPath(sampleRequest()))
                .isInstanceOf(MlRequestRejectedException.class)
                .hasMessageContaining("422");
    }

    @Test
    void rejectedPayloadNeverLeaksTheMlResponseBody() {
        server.expect(requestTo(BASE_URL + "/recommend-learning-path"))
                .andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"detail\":\"learnerSkills is required\",\"learnerId\":42}"));

        assertThatThrownBy(() -> client.recommendLearningPath(sampleRequest()))
                .isInstanceOf(MlRequestRejectedException.class)
                .hasMessageNotContaining("learnerSkills is required")
                .hasMessageNotContaining("learnerId");
    }

    @Test
    void badRequestBecomesRequestRejected() {
        server.expect(requestTo(BASE_URL + "/recommend-learning-path"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"detail\":\"invalid level\"}"));

        assertThatThrownBy(() -> client.recommendLearningPath(sampleRequest()))
                .isInstanceOf(MlRequestRejectedException.class);
    }

    @Test
    void serverErrorBecomesServiceUnavailable() {
        server.expect(requestTo(BASE_URL + "/recommend-learning-path"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> client.recommendLearningPath(sampleRequest()))
                .isInstanceOf(MlServiceUnavailableException.class)
                .hasMessageContaining("500");
    }

    @Test
    void connectionFailureBecomesServiceUnavailable() {
        server.expect(requestTo(BASE_URL + "/recommend-learning-path"))
                .andRespond(withException(new IOException("connection refused")));

        assertThatThrownBy(() -> client.recommendLearningPath(sampleRequest()))
                .isInstanceOf(MlServiceUnavailableException.class)
                .hasMessageContaining("could not be reached");
    }

    @Test
    void readTimeoutBecomesServiceUnavailable() {
        server.expect(requestTo(BASE_URL + "/recommend-learning-path"))
                .andRespond(withException(new SocketTimeoutException("Read timed out")));

        assertThatThrownBy(() -> client.recommendLearningPath(sampleRequest()))
                .isInstanceOf(MlServiceUnavailableException.class)
                .hasMessageContaining("could not be reached");
    }

    @Test
    void emptyBodyBecomesServiceUnavailable() {
        server.expect(requestTo(BASE_URL + "/recommend-learning-path"))
                .andRespond(withSuccess("", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.recommendLearningPath(sampleRequest()))
                .isInstanceOf(MlServiceUnavailableException.class)
                .hasMessageContaining("empty body");
    }

    @Test
    void postsGapPredictionToItsOwnEndpoint() {
        server.expect(requestTo(BASE_URL + "/predict-gaps"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {
                          "learnerId": 7,
                          "targetJobId": 3,
                          "overallReadinessIndex": 0.5,
                          "priorityGaps": []
                        }
                        """, MediaType.APPLICATION_JSON));

        var response = client.predictGaps(new io.skillgap.backend.recommendation.client.dto.MlGapPredictionRequest(
                7, 3, List.of(new io.skillgap.backend.recommendation.client.dto.MlSkillInput(1, "Kubernetes", 40.0, 80.0))));

        assertThat(response.overallReadinessIndex()).isEqualTo(0.5);
        server.verify();
    }

    @Test
    void propertiesTrimTrailingSlashSoPathsAreNotDoubled() {
        MlServiceProperties withSlash = new MlServiceProperties(
                "http://ml.test/api/v1/", Duration.ofSeconds(2), Duration.ofSeconds(5));

        assertThat(withSlash.baseUrl()).isEqualTo("http://ml.test/api/v1");
    }

    @Test
    void propertiesRejectNonPositiveTimeouts() {
        assertThatThrownBy(() -> new MlServiceProperties(BASE_URL, Duration.ZERO, Duration.ofSeconds(5)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("connect-timeout");

        assertThatThrownBy(() -> new MlServiceProperties(BASE_URL, Duration.ofSeconds(2), Duration.ofSeconds(-1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("read-timeout");
    }
}
