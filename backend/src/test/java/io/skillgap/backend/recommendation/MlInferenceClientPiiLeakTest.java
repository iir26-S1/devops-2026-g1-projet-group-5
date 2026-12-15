package io.skillgap.backend.recommendation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import io.skillgap.backend.recommendation.client.MlInferenceClient;
import io.skillgap.backend.recommendation.client.MlRequestRejectedException;
import io.skillgap.backend.recommendation.client.MlServiceProperties;
import io.skillgap.backend.recommendation.client.MlServiceUnavailableException;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathRequest;
import io.skillgap.backend.recommendation.client.dto.MlPrioritySkillLevel;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Guards the US-09 requirement that no learner-derived data can escape through an exception message,
 * its cause, or its stack trace. The probe payload stands in for learner-derived features.
 */
class MlInferenceClientPiiLeakTest {

    private static final String BASE_URL = "http://ml.test/api/v1";
    private static final String PROBE = "learner-email-probe-7f3a9c";

    private MlInferenceClient client;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new MlInferenceClient(
                builder, new MlServiceProperties(BASE_URL, Duration.ofSeconds(2), Duration.ofSeconds(5)));
    }

    private MlLearningPathRequest sampleRequest() {
        return new MlLearningPathRequest(
                7, List.of(new MlPrioritySkillLevel(1, "Kubernetes", 2, 4)), List.of("Docker"), 3);
    }

    private String describeThrowable(Throwable throwable) {
        StringBuilder dump = new StringBuilder();
        Throwable current = throwable;
        int depth = 0;
        while (current != null && depth < 10) {
            dump.append(current.getClass().getName())
                    .append(" :: ")
                    .append(current.getMessage())
                    .append('\n');
            for (StackTraceElement element : current.getStackTrace()) {
                dump.append("  at ").append(element).append('\n');
            }
            current = current.getCause();
            depth++;
        }
        return dump.toString();
    }

    @Test
    void errorStatusWithBodyLeaksNothingThroughMessageCauseOrStackTrace() {
        server.expect(requestTo(BASE_URL + "/recommend-learning-path"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"detail\":\"" + PROBE + "\",\"learnerId\":7}"));
        server.expect(requestTo(BASE_URL + "/recommend-learning-path"))
                .andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"detail\":\"" + PROBE + "\"}"));

        Throwable unavailable = org.assertj.core.api.Assertions.catchThrowable(
                () -> client.recommendLearningPath(sampleRequest()));
        Throwable rejected = org.assertj.core.api.Assertions.catchThrowable(
                () -> client.recommendLearningPath(sampleRequest()));

        assertThat(unavailable).isInstanceOf(MlServiceUnavailableException.class);
        assertThat(rejected).isInstanceOf(MlRequestRejectedException.class);

        assertThat(describeThrowable(unavailable)).doesNotContain(PROBE).doesNotContain("learnerId");
        assertThat(describeThrowable(rejected)).doesNotContain(PROBE).doesNotContain("learnerId");
    }

    @Test
    void unreachableServiceDoesNotCarryTheRequestPayloadAsCause() {
        server.expect(requestTo(BASE_URL + "/recommend-learning-path"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        Throwable throwable = org.assertj.core.api.Assertions.catchThrowable(
                () -> client.recommendLearningPath(sampleRequest()));

        assertThat(throwable).isInstanceOf(MlServiceUnavailableException.class);
        assertThat(describeThrowable(throwable)).doesNotContain("learnerSkills").doesNotContain("prioritySkills");
    }
}
