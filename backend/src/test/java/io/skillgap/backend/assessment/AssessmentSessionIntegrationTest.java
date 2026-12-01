package io.skillgap.backend.assessment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.assessment.domain.AssessmentSessionStatus;
import io.skillgap.backend.assessment.repository.AssessmentDiagnosticReportRepository;
import io.skillgap.backend.assessment.repository.AssessmentSessionRepository;
import io.skillgap.backend.assessment.repository.QuestionRepository;
import io.skillgap.backend.authentication.security.JwtTokenService;
import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.domain.JobSkillRequirement;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.repository.JobRepository;
import io.skillgap.backend.framework.repository.SkillRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AssessmentSessionIntegrationTest {

    private static final String ASSESSMENTS = "/api/v1/assessments";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserAccountRepository users;

    @Autowired
    private JobRepository jobs;

    @Autowired
    private SkillRepository skills;

    @Autowired
    private QuestionRepository questions;

    @Autowired
    private AssessmentSessionRepository sessions;

    @Autowired
    private AssessmentDiagnosticReportRepository reports;

    @Autowired
    private JwtTokenService jwtTokens;

    @Test
    void startAutosaveResumeAndSubmit_shouldKeepAnswerKeysPrivateAndPersistDiagnostic() throws Exception {
        Fixture fixture = createFixture(2, 2);

        JsonNode started = startSession(fixture);
        long assessmentId = started.get("assessmentId").asLong();
        JsonNode questionItems = started.get("questions");
        long firstQuestionId = questionItems.get(0).get("id").asLong();

        mockMvc.perform(put(ASSESSMENTS + "/sessions/{id}/answers", assessmentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"questionId": %d, "selectedOptionIds": [0]}
                            """.formatted(firstQuestionId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questionId").value(firstQuestionId))
                .andExpect(jsonPath("$.selectedOptionIds[0]").value(0))
                .andExpect(jsonPath("$.savedAt").isNotEmpty());

        mockMvc.perform(get(ASSESSMENTS + "/sessions/active")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assessmentId").value(assessmentId))
                .andExpect(jsonPath("$.answeredQuestionCount").value(1));

        mockMvc.perform(get(ASSESSMENTS + "/sessions/{id}", assessmentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.questions[0].selectedOptionIds[0]").value(0))
                .andExpect(jsonPath("$.questions[0].correctOptionIndexes").doesNotExist())
                .andExpect(jsonPath("$.questions[0].explanation").doesNotExist());

        String submitBody = submitBody(questionItems);
        mockMvc.perform(post(ASSESSMENTS + "/{id}/submit", assessmentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(submitBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assessmentId").value(assessmentId))
                .andExpect(jsonPath("$.questionCount").value(4))
                .andExpect(jsonPath("$.skillScores.length()").value(2));

        assertThat(sessions.findById(assessmentId).orElseThrow().getStatus())
                .isEqualTo(AssessmentSessionStatus.COMPLETED);
        assertThat(reports.findByAssessmentIdAndLearnerId(
                assessmentId,
                fixture.learner().getId()
        )).isPresent();

        mockMvc.perform(get(ASSESSMENTS + "/sessions/active")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.token()))
                .andExpect(status().isNoContent());

        JsonNode restarted = startSession(fixture);
        assertThat(restarted.get("assessmentId").asLong()).isNotEqualTo(assessmentId);

        mockMvc.perform(put(ASSESSMENTS + "/sessions/{id}/answers", assessmentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"questionId": %d, "selectedOptionIds": [0]}
                            """.formatted(firstQuestionId)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void startAssessment_shouldApplyQuestionBudgetAndCoverEveryCompetency() throws Exception {
        Fixture fixture = createFixture(13, 2);

        JsonNode started = startSession(fixture);

        assertThat(started.get("questionBudget").asInt()).isEqualTo(24);
        assertThat(started.get("questions").size()).isEqualTo(24);
        assertThat(distinctSkillCount(started.get("questions"))).isEqualTo(13);
    }

    @Test
    void startAssessment_shouldExcludeArchivedSkillsFromTheQuestionBudget() throws Exception {
        Fixture fixture = createFixture(2, 2);
        Skill archivedSkill = fixture.skills().get(1);
        archivedSkill.setActive(false);
        skills.saveAndFlush(archivedSkill);

        MvcResult result = mockMvc.perform(post(ASSESSMENTS + "/start")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"jobId": %d}
                            """.formatted(fixture.job().getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.questionBudget").value(2))
                .andExpect(jsonPath("$.questions.length()").value(2))
                .andReturn();

        JsonNode started = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(distinctSkillCount(started.get("questions"))).isEqualTo(1);
        assertThat(started.get("questions").get(0).get("skillId").asLong())
                .isEqualTo(fixture.skills().get(0).getId());
    }

    @Test
    void getSession_forAnotherLearner_shouldReturnNotFound() throws Exception {
        Fixture fixture = createFixture(1, 2);
        JsonNode started = startSession(fixture);
        UserAccount otherLearner = users.saveAndFlush(new UserAccount(
                "assessment-other-" + UUID.randomUUID() + "@skillgap.io",
                "password",
                "Other Learner",
                UserRole.LEARNER
        ));

        mockMvc.perform(get(ASSESSMENTS + "/sessions/{id}", started.get("assessmentId").asLong())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtTokens.createToken(otherLearner)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void startAssessment_whenQuestionBankCannotFillBudget_shouldReturnConflict() throws Exception {
        Fixture fixture = createFixture(2, 1);

        mockMvc.perform(post(ASSESSMENTS + "/start")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"jobId": %d}
                            """.formatted(fixture.job().getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "The question bank does not contain enough questions to fill this assessment"
                ));
    }

    @Test
    void startAssessment_whenSessionIsAlreadyInProgress_shouldReturnConflict() throws Exception {
        Fixture fixture = createFixture(1, 2);
        startSession(fixture);

        mockMvc.perform(post(ASSESSMENTS + "/start")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"jobId": %d}
                            """.formatted(fixture.job().getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "Resume your in-progress assessment before starting another one"
                ));
    }

    @Test
    void submitAssessment_withNullAnswer_shouldReturnBadRequestAndKeepSessionInProgress() throws Exception {
        Fixture fixture = createFixture(1, 2);
        JsonNode started = startSession(fixture);
        long assessmentId = started.get("assessmentId").asLong();

        mockMvc.perform(post(ASSESSMENTS + "/{id}/submit", assessmentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"answers":[null]}
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        assertThat(sessions.findById(assessmentId).orElseThrow().getStatus())
                .isEqualTo(AssessmentSessionStatus.IN_PROGRESS);
    }

    private JsonNode startSession(Fixture fixture) throws Exception {
        MvcResult result = mockMvc.perform(post(ASSESSMENTS + "/start")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"jobId": %d}
                            """.formatted(fixture.job().getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.questionBudget").value(Math.min(fixture.skills().size() * 2, 24)))
                .andExpect(jsonPath("$.questions[0].options").isArray())
                .andExpect(jsonPath("$.questions[0].correctOptionIndexes").doesNotExist())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String submitBody(JsonNode questionItems) {
        var answers = objectMapper.createArrayNode();
        questionItems.forEach(question -> {
            var answer = objectMapper.createObjectNode();
            answer.put("questionId", question.get("id").asLong());
            answer.putArray("selectedOptionIds").add(0);
            answers.add(answer);
        });
        var request = objectMapper.createObjectNode();
        request.set("answers", answers);
        return request.toString();
    }

    private int distinctSkillCount(JsonNode questionItems) {
        return (int) java.util.stream.StreamSupport.stream(questionItems.spliterator(), false)
                .map(item -> item.get("skillId").asLong())
                .distinct()
                .count();
    }

    private Fixture createFixture(int competencyCount, int questionsPerCompetency) {
        String suffix = UUID.randomUUID().toString();
        Job job = jobs.saveAndFlush(new Job("Assessment Role " + suffix, "Assessment fixture", "Test"));
        List<Skill> jobSkills = new ArrayList<>();

        for (int skillIndex = 0; skillIndex < competencyCount; skillIndex++) {
            Skill skill = skills.saveAndFlush(new Skill(
                    "Assessment Skill " + skillIndex + " " + suffix,
                    "Test",
                    "Assessment fixture"
            ));
            jobSkills.add(skill);
            job.getSkills().add(new JobSkillRequirement(job, skill, 3));
        }
        jobs.saveAndFlush(job);

        for (Skill skill : jobSkills) {
            for (int questionIndex = 0; questionIndex < questionsPerCompetency; questionIndex++) {
                questions.saveAndFlush(new io.skillgap.backend.assessment.domain.Question(
                        skill,
                        "Question " + questionIndex + " for " + skill.getName(),
                        questionIndex + 1,
                        List.of("Option A", "Option B", "Option C", "Option D"),
                        List.of(0),
                        "Diagnostic explanation"
                ));
            }
        }

        UserAccount learner = new UserAccount(
                "assessment-" + suffix + "@skillgap.io",
                "password",
                "Assessment Learner",
                UserRole.LEARNER
        );
        learner.selectTargetJob(job);
        learner = users.saveAndFlush(learner);
        return new Fixture(learner, job, List.copyOf(jobSkills), jwtTokens.createToken(learner));
    }

    private record Fixture(UserAccount learner, Job job, List<Skill> skills, String token) {
    }
}
