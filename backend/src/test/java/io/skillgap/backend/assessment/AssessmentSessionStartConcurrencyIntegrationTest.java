package io.skillgap.backend.assessment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.assessment.domain.AssessmentSession;
import io.skillgap.backend.assessment.domain.AssessmentSessionStatus;
import io.skillgap.backend.assessment.domain.Question;
import io.skillgap.backend.assessment.repository.AssessmentSessionRepository;
import io.skillgap.backend.assessment.repository.QuestionRepository;
import io.skillgap.backend.authentication.security.JwtTokenService;
import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.domain.JobSkillRequirement;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.repository.JobRepository;
import io.skillgap.backend.framework.repository.SkillRepository;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class AssessmentSessionStartConcurrencyIntegrationTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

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
    private JwtTokenService jwtTokens;

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", POSTGRES::getDriverClassName);
        registry.add("spring.jpa.database-platform", () -> "org.hibernate.dialect.PostgreSQLDialect");
        registry.add("spring.jpa.properties.hibernate.dialect", () -> "org.hibernate.dialect.PostgreSQLDialect");
    }

    @Test
    void start_whenRequestsAreConcurrent_shouldCreateOnlyOneInProgressSession() throws Exception {
        Fixture fixture = createFixture();
        var executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            var first = executor.submit(() -> startAssessment(fixture, ready, start));
            var second = executor.submit(() -> startAssessment(fixture, ready, start));

            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            List<Integer> statuses = List.of(
                    first.get(30, TimeUnit.SECONDS).getResponse().getStatus(),
                    second.get(30, TimeUnit.SECONDS).getResponse().getStatus()
            );
            assertThat(statuses).containsExactlyInAnyOrder(201, 409);

            List<AssessmentSession> learnerSessions = sessions.findAll().stream()
                    .filter(session -> session.getLearnerId().equals(fixture.learnerId()))
                    .toList();
            assertThat(learnerSessions).hasSize(1);
            assertThat(learnerSessions.get(0).getStatus()).isEqualTo(AssessmentSessionStatus.IN_PROGRESS);
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private MvcResult startAssessment(Fixture fixture, CountDownLatch ready, CountDownLatch start)
            throws Exception {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Timed out waiting for concurrent assessment requests to start");
        }
        return mockMvc.perform(post("/api/v1/assessments/start")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"jobId": %d}
                            """.formatted(fixture.jobId())))
                .andReturn();
    }

    private Fixture createFixture() {
        String suffix = UUID.randomUUID().toString();
        Job job = jobs.saveAndFlush(new Job("Concurrent Assessment " + suffix, "Test fixture", "Test"));
        Skill skill = skills.saveAndFlush(new Skill("Concurrent Skill " + suffix, "Test", "Test fixture"));
        job.getSkills().add(new JobSkillRequirement(job, skill, 3));
        jobs.saveAndFlush(job);

        questions.saveAndFlush(new Question(
                skill,
                "Concurrent question A",
                1,
                List.of("Option A", "Option B", "Option C", "Option D"),
                List.of(0),
                "Diagnostic explanation"
        ));
        questions.saveAndFlush(new Question(
                skill,
                "Concurrent question B",
                2,
                List.of("Option A", "Option B", "Option C", "Option D"),
                List.of(1),
                "Diagnostic explanation"
        ));

        UserAccount learner = new UserAccount(
                "concurrent-assessment-" + suffix + "@skillgap.io",
                "password",
                "Concurrent Learner",
                UserRole.LEARNER
        );
        learner.selectTargetJob(job);
        learner = users.saveAndFlush(learner);
        return new Fixture(learner.getId(), job.getId(), jwtTokens.createToken(learner));
    }

    private record Fixture(Long learnerId, Long jobId, String token) {
    }
}
