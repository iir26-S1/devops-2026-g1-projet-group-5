package io.skillgap.backend.recommendation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.authentication.security.JwtTokenService;
import io.skillgap.backend.common.error.ApiExceptionHandler;
import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.repository.JobRepository;
import io.skillgap.backend.framework.repository.RequirementRepository;
import io.skillgap.backend.framework.repository.SkillRepository;
import io.skillgap.backend.recommendation.client.MlInferenceClient;
import io.skillgap.backend.recommendation.client.MlServiceUnavailableException;
import io.skillgap.backend.recommendation.client.dto.MlGapPredictionResponse;
import io.skillgap.backend.recommendation.domain.AssessedSkillLevel;
import io.skillgap.backend.recommendation.domain.SkillLevelProvider;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RecommendationUnavailabilityLoggingTest {

    private static final String ENDPOINT = "/api/v1/learners/me/learning-path";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private RequirementRepository requirementRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenService jwtTokenService;

    @MockBean
    private MlInferenceClient mlInferenceClient;

    @MockBean
    private SkillLevelProvider skillLevelProvider;

    private final Logger handlerLogger = (Logger) LoggerFactory.getLogger(ApiExceptionHandler.class);
    private ListAppender<ILoggingEvent> appender;

    private UserAccount learner;
    private Skill skill;

    @BeforeEach
    void setUp() {
        userAccountRepository.deleteAll();

        learner = userAccountRepository.save(new UserAccount(
                "secret.learner@skillgap.io",
                passwordEncoder.encode("secret-pass-1"),
                "Sensitive Learner Name",
                UserRole.LEARNER));

        Job job = jobRepository.findByTitleIgnoreCase("DevOps Engineer").orElseThrow();
        learner.selectTargetJob(job);
        learner = userAccountRepository.save(learner);

        skill = skillRepository.findAll().stream()
                .filter(candidate -> requirementRepository
                        .findByJobIdAndSkillId(job.getId(), candidate.getId()).isPresent())
                .findFirst()
                .orElseThrow();

        when(skillLevelProvider.assessedLevels(learner.getId()))
                .thenReturn(requirementRepository.findByJobIdAndSkillActiveTrue(job.getId()).stream()
                        .map(requirement -> new AssessedSkillLevel(
                                requirement.getSkill().getId(),
                                requirement.getSkill().getId().equals(skill.getId())
                                        ? 2
                                        : requirement.getTargetLevel(),
                                requirement.getTargetLevel()))
                        .toList());
        when(mlInferenceClient.recommendLearningPath(any()))
                .thenThrow(new MlServiceUnavailableException(
                        "ML service could not be reached for /recommend-learning-path"));
        when(mlInferenceClient.predictGaps(any())).thenReturn(new MlGapPredictionResponse(
                learner.getId().intValue(),
                job.getId().intValue(),
                0.5,
                List.of()));

        appender = new ListAppender<>();
        appender.start();
        handlerLogger.addAppender(appender);
    }

    @AfterEach
    void tearDown() {
        handlerLogger.detachAppender(appender);
    }

    @Test
    void unavailableRecommendationLogsStructuredEventWithoutPersonalData() throws Exception {
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maxRecommendations\":3}"))
                .andExpect(status().isServiceUnavailable());

        assertThat(appender.list).isNotEmpty();

        String logged = appender.list.stream()
                .map(ILoggingEvent::getFormattedMessage)
                .reduce("", (left, right) -> left + "\n" + right);

        assertThat(logged).doesNotContain("secret.learner@skillgap.io");
        assertThat(logged).doesNotContain("Sensitive Learner Name");
        assertThat(logged).doesNotContain("secret-pass-1");
        assertThat(logged).doesNotContain(token);
        assertThat(logged).doesNotContain("maxRecommendations");

        ILoggingEvent event = appender.list.stream()
                .filter(candidate -> candidate.getKeyValuePairs().stream()
                        .anyMatch(pair -> "recommendation.unavailable".equals(pair.value)))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no structured recommendation.unavailable event logged"));

        assertThat(event.getLevel().toString()).isEqualTo("ERROR");
        assertThat(event.getKeyValuePairs())
                .anyMatch(pair -> "httpStatus".equals(pair.key) && Integer.valueOf(503).equals(pair.value))
                .anyMatch(pair -> "requestPath".equals(pair.key)
                        && ENDPOINT.equals(pair.value));
    }
}
