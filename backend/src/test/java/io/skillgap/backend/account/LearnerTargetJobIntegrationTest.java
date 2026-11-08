package io.skillgap.backend.account;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.authentication.security.JwtTokenService;
import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.repository.JobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LearnerTargetJobIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenService jwtTokenService;

    private UserAccount learner;
    private UserAccount admin;
    private Job activeJob;
    private Job secondActiveJob;
    private Job inactiveJob;

    @BeforeEach
    void setUp() {
        userAccountRepository.deleteAll();

        learner = userAccountRepository.save(new UserAccount(
                "learner@skillgap.io",
                passwordEncoder.encode("secret-pass-1"),
                "Learner One",
                UserRole.LEARNER
        ));

        admin = userAccountRepository.save(new UserAccount(
                "admin@skillgap.io",
                passwordEncoder.encode("secret-pass-2"),
                "Admin One",
                UserRole.ADMIN
        ));

        activeJob = jobRepository.findByTitleIgnoreCase("DevOps Engineer").orElseThrow();
        secondActiveJob = jobRepository.findByTitleIgnoreCase("Cloud Architect").orElseThrow();

        inactiveJob = jobRepository.findByTitleIgnoreCase("Legacy Role")
                .orElseGet(() -> {
                    Job j = new Job("Legacy Role", "Deprecated role", "Architecture");
                    j.setActive(false);
                    return jobRepository.save(j);
                });
        inactiveJob.setActive(false);
        inactiveJob = jobRepository.save(inactiveJob);
    }

    @Test
    void learnerSelectsActiveProfessionAndPersistsTarget() throws Exception {
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(put("/api/v1/users/me/target-job")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + activeJob.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(learner.getId()))
                .andExpect(jsonPath("$.email").value("learner@skillgap.io"))
                .andExpect(jsonPath("$.targetJobId").value(activeJob.getId()));

        UserAccount reloaded = userAccountRepository.findById(learner.getId()).orElseThrow();
        assertThat(reloaded.getTargetJobId()).isEqualTo(activeJob.getId());

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetJobId").value(activeJob.getId()));
    }

    @Test
    void learnerReplacesExistingTarget() throws Exception {
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(put("/api/v1/users/me/target-job")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + activeJob.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetJobId").value(activeJob.getId()));

        mockMvc.perform(put("/api/v1/users/me/target-job")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + secondActiveJob.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetJobId").value(secondActiveJob.getId()));

        UserAccount reloaded = userAccountRepository.findById(learner.getId()).orElseThrow();
        assertThat(reloaded.getTargetJobId()).isEqualTo(secondActiveJob.getId());
    }

    @Test
    void selectingSameTargetIsIdempotent() throws Exception {
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(put("/api/v1/users/me/target-job")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + activeJob.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetJobId").value(activeJob.getId()));

        mockMvc.perform(put("/api/v1/users/me/target-job")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + activeJob.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetJobId").value(activeJob.getId()));
    }

    @Test
    void missingProfessionReturnsProblemDetail404() throws Exception {
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(put("/api/v1/users/me/target-job")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\": 999999}"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Profession not found"));
    }

    @Test
    void inactiveProfessionReturnsProblemDetail409() throws Exception {
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(put("/api/v1/users/me/target-job")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + inactiveJob.getId() + "}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Conflict"))
                .andExpect(jsonPath("$.detail").value("Profession is inactive and cannot be selected as a target"));
    }

    @Test
    void validationRejectsInvalidJobId() throws Exception {
        String token = jwtTokenService.createToken(learner);

        mockMvc.perform(put("/api/v1/users/me/target-job")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(put("/api/v1/users/me/target-job")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(put("/api/v1/users/me/target-job")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(put("/api/v1/users/me/target-job")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\": -5}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(put("/api/v1/users/me/target-job")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("invalid json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unauthenticatedRequestReturnsProblemDetail401() throws Exception {
        mockMvc.perform(put("/api/v1/users/me/target-job")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\": 1}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.title").value("Authentication required"));
    }

    @Test
    void nonLearnerCannotSelectTargetProfession() throws Exception {
        String adminToken = jwtTokenService.createToken(admin);

        mockMvc.perform(put("/api/v1/users/me/target-job")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + activeJob.getId() + "}"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.title").value("Forbidden"))
                .andExpect(jsonPath("$.detail").value("Access is denied."));
    }

    @Test
    void publicEndpointsRespectActiveStatus() throws Exception {
        mockMvc.perform(get("/api/v1/jobs/" + activeJob.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(activeJob.getId()))
                .andExpect(jsonPath("$.title").value("DevOps Engineer"));

        mockMvc.perform(get("/api/v1/jobs/" + inactiveJob.getId()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/v1/jobs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("DevOps Engineer")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Legacy Role"))));
    }
}

