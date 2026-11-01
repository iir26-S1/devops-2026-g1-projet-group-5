package io.skillgap.backend.authentication;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.authentication.web.dto.RegisterRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RegistrationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void clearUsers() {
        userAccountRepository.deleteAll();
    }

    @Test
    void registersLearnerWithNormalizedEmailAndHashedPassword() throws Exception {
        RegisterRequest request = new RegisterRequest(
                "candidate@engineering.org",
                "secure-password",
                "Candidate User"
        );
        assertThat(request.toString())
                .doesNotContain("secure-password", "candidate@engineering.org", "Candidate User");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": " Candidate@Engineering.org ",
                                  "password": "secure-password",
                                  "fullName": " Candidate User "
                                }
                                """))
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));

        UserAccount savedUser = userAccountRepository.findAll().getFirst();
        assertThat(savedUser.getRole()).isEqualTo(UserRole.LEARNER);
        assertThat(savedUser.getPasswordHash()).isNotEqualTo("secure-password");
        assertThat(passwordEncoder.matches("secure-password", savedUser.getPasswordHash())).isTrue();
    }

    @Test
    void acceptsExistingEmailWithoutCreatingDuplicateOrDisclosingAccountExistence() throws Exception {
        userAccountRepository.save(new UserAccount(
                "user@skillgap.io",
                passwordEncoder.encode("existing-password"),
                "Existing User",
                UserRole.LEARNER
        ));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "USER@SKILLGAP.IO",
                                  "password": "new-password",
                                  "fullName": "New User"
                                }
                                """))
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));

        assertThat(userAccountRepository.count()).isEqualTo(1);
    }

    @Test
    void rejectsInvalidRegistrationDetails() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "not-an-email",
                                  "password": "short",
                                  "fullName": " "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Registration details are invalid"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        assertThat(userAccountRepository.count()).isZero();
    }

    @Test
    void rejectsShortPasswordWithoutExposingItInProblemDetails() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "candidate@engineering.org",
                                  "password": "secret7",
                                  "fullName": "Candidate User"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Password must contain between 8 and 72 characters"))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("secret7")
                )));

        assertThat(userAccountRepository.count()).isZero();
    }
}
