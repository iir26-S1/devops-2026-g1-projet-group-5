package io.skillgap.backend.recommendation.client;

import io.skillgap.backend.recommendation.client.dto.MlGapPredictionRequest;
import io.skillgap.backend.recommendation.client.dto.MlGapPredictionResponse;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathRequest;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
@Slf4j
public class MlInferenceClient {

    private final RestClient restClient;

    public MlInferenceClient(MlServiceProperties properties, RestClient.Builder builder) {
        this.restClient = builder
                .baseUrl(properties.baseUrl())
                .build();
    }

    public MlGapPredictionResponse predictGaps(MlGapPredictionRequest request) {
        return post("/predict-gaps", request, MlGapPredictionResponse.class);
    }

    public MlLearningPathResponse recommendLearningPath(MlLearningPathRequest request) {
        return post("/recommend-learning-path", request, MlLearningPathResponse.class);
    }

    private <T> T post(String path, Object body, Class<T> responseType) {
        try {
            T result = restClient.post()
                    .uri(path)
                    .body(body)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (httpRequest, httpResponse) -> {
                        throw new MlServiceUnavailableException(
                                "ML service rejected %s with status %s".formatted(
                                        path, httpResponse.getStatusCode().value())
                        );
                    })
                    .body(responseType);
            if (result == null) {
                throw new MlServiceUnavailableException("ML service returned an empty body for " + path);
            }
            return result;
        } catch (RestClientException exception) {
            log.error("ML inference call to {} failed", path, exception);
            throw new MlServiceUnavailableException("ML inference call to %s failed".formatted(path), exception);
        }
    }
}
