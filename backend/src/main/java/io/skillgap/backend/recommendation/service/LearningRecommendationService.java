package io.skillgap.backend.recommendation.service;

import io.skillgap.backend.recommendation.client.MlInferenceClient;
import io.skillgap.backend.recommendation.client.dto.MlGapPredictionRequest;
import io.skillgap.backend.recommendation.client.dto.MlGapPredictionResponse;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathRequest;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathResponse;
import io.skillgap.backend.recommendation.client.dto.MlModuleRecommendation;
import io.skillgap.backend.recommendation.mapper.RecommendationMapper;
import io.skillgap.backend.recommendation.web.dto.LearningPathResponse;
import io.skillgap.backend.recommendation.web.dto.RecommendationRequest;
import io.skillgap.backend.recommendation.web.dto.SkillAssessmentInput;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Orchestrates gap prediction and learning-path ranking. Database reads finish
 * before the ML service is called so network latency never holds a database
 * connection, as required by ADR 002.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LearningRecommendationService {

    private static final int DEFAULT_MAX_RECOMMENDATIONS = 5;

    private final RecommendationInputAssembler assembler;
    private final MlInferenceClient mlClient;
    private final RecommendationMapper mapper;

    public LearningPathResponse recommend(Long learnerId, Long targetJobId, RecommendationRequest request) {
        RecommendationInputAssembler.RecommendationInputs inputs =
                assembler.assemble(targetJobId, observedLevels(request));

        MlGapPredictionResponse prediction = mlClient.predictGaps(new MlGapPredictionRequest(
                learnerId,
                targetJobId,
                inputs.assessments()
        ));

        if (prediction.priorityGaps().isEmpty()) {
            return mapper.toResponse(targetJobId, prediction, emptyPath(learnerId, targetJobId));
        }

        int maxRecommendations = request.maxRecommendations() == null
                ? DEFAULT_MAX_RECOMMENDATIONS
                : request.maxRecommendations();

        MlLearningPathResponse path = mlClient.recommendLearningPath(new MlLearningPathRequest(
                learnerId,
                targetJobId,
                prediction.priorityGaps(),
                inputs.resourceCandidates(),
                maxRecommendations
        ));

        if (path.recommendations().isEmpty()) {
            throw new RecommendationNotAvailableException(
                    "No active catalog resource matches the identified gaps for profession " + targetJobId);
        }

        log.debug(
                "Ranked {} modules for learner {} against profession {} with model {}",
                path.recommendations().size(),
                learnerId,
                targetJobId,
                path.modelVersion()
        );

        return mapper.toResponse(targetJobId, prediction, path);
    }

    private MlLearningPathResponse emptyPath(Long learnerId, Long targetJobId) {
        return new MlLearningPathResponse(
                learnerId,
                targetJobId,
                "ML_MODEL",
                "ONLINE",
                "",
                "",
                Instant.now(),
                List.<MlModuleRecommendation>of()
        );
    }

    private Map<Long, Integer> observedLevels(RecommendationRequest request) {
        return request.skillAssessments().stream()
                .collect(Collectors.toMap(
                        SkillAssessmentInput::skillId,
                        SkillAssessmentInput::currentLevel,
                        (left, right) -> left
                ));
    }
}