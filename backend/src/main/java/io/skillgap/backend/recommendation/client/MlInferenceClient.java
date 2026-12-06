package io.skillgap.backend.recommendation.client;

import io.skillgap.backend.recommendation.client.dto.MlGapPredictionRequest;
import io.skillgap.backend.recommendation.client.dto.MlGapPredictionResponse;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathRequest;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
@RequiredArgsConstructor
public class MlInferenceClient {

    static final String PREDICT_GAPS_PATH = "/predict-gaps";
    static final String RECOMMEND_PATH = "/recommend-learning-path";

    private final RestClient.Builder mlRestClientBuilder;
    private final MlServiceProperties properties;

    public MlGapPredictionResponse predictGaps(MlGapPredictionRequest request) {
        return post(PREDICT_GAPS_PATH, request, MlGapPredictionResponse.class);
    }

    public MlLearningPathResponse recommendLearningPath(MlLearningPathRequest request) {
        return post(RECOMMEND_PATH, request, MlLearningPathResponse.class);
    }

    private <T> T post(String path, Object body, Class<T> responseType) {
        String uri = properties.baseUrl() + path;
        T response;
        try {
            response = mlRestClientBuilder.build()
                    .post()
                    .uri(uri)
                    .body(body)
                    .retrieve()
                    .body(responseType);
        } catch (ResourceAccessException exception) {
            log.error("ML service unreachable at {}", path, exception);
            throw new MlServiceUnavailableException(
                    "ML service could not be reached for " + path, exception);
        } catch (RestClientResponseException exception) {
            log.error("ML service returned HTTP {} on {}", exception.getStatusCode().value(), path,
                    exception);
            throw translateStatus(path, exception);
        } catch (RestClientException exception) {
            log.error("ML service call failed on {}", path, exception);
            throw new MlServiceUnavailableException(
                    "ML service call failed for " + path, exception);
        }
        if (response == null) {
            log.error("ML service returned an empty body on {}", path);
            throw new MlServiceUnavailableException("ML service returned an empty body for " + path);
        }
        return response;
    }

    private RuntimeException translateStatus(String path, RestClientResponseException exception) {
        HttpStatus status = HttpStatus.resolve(exception.getStatusCode().value());
        if (status == HttpStatus.UNPROCESSABLE_ENTITY || status == HttpStatus.BAD_REQUEST) {
            return new MlRequestRejectedException(
                    "ML service rejected the payload for " + path + ": " + exception.getResponseBodyAsString(),
                    exception);
        }
        return new MlServiceUnavailableException(
                "ML service returned HTTP " + exception.getStatusCode().value() + " for " + path,
                exception);
    }
}
