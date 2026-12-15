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
            log.atError()
                    .addKeyValue("event", "ml_service.unreachable")
                    .addKeyValue("mlPath", path)
                    .addKeyValue("exceptionType", exception.getClass().getSimpleName())
                    .log("ML service could not be reached");
            throw new MlServiceUnavailableException("ML service could not be reached for " + path, exception);
        } catch (RestClientResponseException exception) {
            int status = exception.getStatusCode().value();
            log.atError()
                    .addKeyValue("event", "ml_service.error_status")
                    .addKeyValue("mlPath", path)
                    .addKeyValue("httpStatus", status)
                    .log("ML service returned an error status");
            throw translateStatus(path, status);
        } catch (RestClientException exception) {
            log.atError()
                    .addKeyValue("event", "ml_service.call_failed")
                    .addKeyValue("mlPath", path)
                    .addKeyValue("exceptionType", exception.getClass().getSimpleName())
                    .log("ML service call failed");
            throw new MlServiceUnavailableException("ML service call failed for " + path, exception);
        }
        if (response == null) {
            log.atError()
                    .addKeyValue("event", "ml_service.empty_body")
                    .addKeyValue("mlPath", path)
                    .log("ML service returned an empty body");
            throw new MlServiceUnavailableException("ML service returned an empty body for " + path);
        }
        return response;
    }

    private RuntimeException translateStatus(String path, int status) {
        if (status == HttpStatus.UNPROCESSABLE_ENTITY.value() || status == HttpStatus.BAD_REQUEST.value()) {
            return new MlRequestRejectedException(path, status);
        }
        return new MlServiceUnavailableException("ML service returned HTTP " + status + " for " + path);
    }
}
