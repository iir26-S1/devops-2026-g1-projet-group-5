package io.skillgap.backend.recommendation;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.skillgap.backend.recommendation.client.dto.MlCourseRecommendation;
import io.skillgap.backend.recommendation.client.dto.MlGapPredictionRequest;
import io.skillgap.backend.recommendation.client.dto.MlGapPredictionResponse;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathRequest;
import io.skillgap.backend.recommendation.client.dto.MlLearningPathResponse;
import io.skillgap.backend.recommendation.client.dto.MlPrioritySkillLevel;
import io.skillgap.backend.recommendation.client.dto.MlSkillInput;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;

@JsonTest
class MlContractSerializationTest {

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void learningPathRequestSerializesToFastApiContract() throws Exception {
        MlLearningPathRequest request = new MlLearningPathRequest(
                7,
                List.of(new MlPrioritySkillLevel(1, "Docker", 2, 4)),
                List.of("Linux Administration", "Git & Testing"),
                3);

        String json = objectMapper.writeValueAsString(request);

        assertThat(objectMapper.readTree(json))
                .isEqualTo(objectMapper.readTree("""
                        {
                          "learnerId": 7,
                          "prioritySkills": [
                            {"skillId": 1, "skillName": "Docker", "currentLevel": 2, "targetLevel": 4}
                          ],
                          "learnerSkills": ["Linux Administration", "Git & Testing"],
                          "maxRecommendations": 3
                        }
                        """));
    }

    @Test
    void learningPathRequestAlwaysEmitsLearnerSkillsEvenWhenEmpty() throws Exception {
        MlLearningPathRequest request = new MlLearningPathRequest(
                7,
                List.of(new MlPrioritySkillLevel(1, "Docker", 1, 5)),
                List.of(),
                1);

        String json = objectMapper.writeValueAsString(request);

        assertThat(objectMapper.readTree(json).has("learnerSkills")).isTrue();
        assertThat(objectMapper.readTree(json).get("learnerSkills").isArray()).isTrue();
        assertThat(objectMapper.readTree(json).get("learnerSkills")).isEmpty();
    }

    @Test
    void learningPathResponseDeserializesRealMlPayload() throws Exception {
        String payload = """
                {
                  "learnerId": 7,
                  "recommendationSource": "ML_MODEL",
                  "modelStatus": "ONLINE",
                  "modelVersion": "sha256:d0aed7c64e68",
                  "recommendations": [
                    {
                      "courseId": "2",
                      "title": "DevOps Fundamentals",
                      "provider": "Advancing Women in Tech",
                      "targetSkillId": 1,
                      "estimatedHours": 10,
                      "difficulty": "BEGINNER",
                      "confidenceScore": 0.6471
                    }
                  ]
                }
                """;

        MlLearningPathResponse response = objectMapper.readValue(payload, MlLearningPathResponse.class);

        assertThat(response.learnerId()).isEqualTo(7);
        assertThat(response.recommendationSource()).isEqualTo("ML_MODEL");
        assertThat(response.modelStatus()).isEqualTo("ONLINE");
        assertThat(response.modelVersion()).isEqualTo("sha256:d0aed7c64e68");
        assertThat(response.recommendations()).hasSize(1);

        MlCourseRecommendation course = response.recommendations().getFirst();
        assertThat(course.courseId()).isEqualTo("2");
        assertThat(course.provider()).isEqualTo("Advancing Women in Tech");
        assertThat(course.targetSkillId()).isEqualTo(1);
        assertThat(course.estimatedHours()).isEqualTo(10);
        assertThat(course.difficulty()).isEqualTo("BEGINNER");
        assertThat(course.confidenceScore()).isEqualTo(0.6471);
    }

    @Test
    void learningPathResponseToleratesEmptyRecommendations() throws Exception {
        String payload = """
                {
                  "learnerId": 7,
                  "recommendationSource": "ML_MODEL",
                  "modelStatus": "UNAVAILABLE",
                  "modelVersion": "sha256:000000000000",
                  "recommendations": []
                }
                """;

        MlLearningPathResponse response = objectMapper.readValue(payload, MlLearningPathResponse.class);

        assertThat(response.recommendations()).isEmpty();
        assertThat(response.modelStatus()).isEqualTo("UNAVAILABLE");
    }

    @Test
    void gapPredictionRequestSerializesToFastApiContract() throws Exception {
        MlGapPredictionRequest request = new MlGapPredictionRequest(
                7,
                3,
                List.of(new MlSkillInput(1, "Kubernetes", 40.0, 80.0)));

        String json = objectMapper.writeValueAsString(request);

        assertThat(objectMapper.readTree(json)).isEqualTo(objectMapper.readTree("""
                {
                  "learnerId": 7,
                  "targetJobId": 3,
                  "skillAssessments": [
                    {"skillId": 1, "skillName": "Kubernetes", "currentScore": 40.0, "requiredScore": 80.0}
                  ]
                }
                """));
    }

    @Test
    void gapPredictionResponseDeserializes() throws Exception {
        String payload = """
                {
                  "learnerId": 7,
                  "targetJobId": 3,
                  "overallReadinessIndex": 0.42,
                  "priorityGaps": [
                    {"skillId": 1, "skillName": "Kubernetes", "severity": "CRITICAL", "gapScore": 0.8}
                  ]
                }
                """;

        MlGapPredictionResponse response = objectMapper.readValue(payload, MlGapPredictionResponse.class);

        assertThat(response.overallReadinessIndex()).isEqualTo(0.42);
        assertThat(response.priorityGaps()).hasSize(1);
        assertThat(response.priorityGaps().getFirst().severity()).isEqualTo("CRITICAL");
    }
}
