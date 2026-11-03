package io.skillgap.backend.authentication;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.authentication.web.dto.LoginRequest;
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
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthenticationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void createUser() {
        userAccountRepository.deleteAll();
        userAccountRepository.save(new UserAccount(
                "candidate@engineering.org",
                passwordEncoder.encode("secure-password"),
                "Candidate User",
                UserRole.LEARNER
        ));
    }

    @Test
    void authenticatesNormalizedEmailAndReturnsUsableBearerToken() throws Exception {
        LoginRequest request = new LoginRequest("candidate@engineering.org", "secure-password");
        assertThat(request.toString()).doesNotContain("candidate@engineering.org", "secure-password");

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": " Candidate@Engineering.org ",
                                  "password": "secure-password"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInSeconds").value(3600))
                .andExpect(jsonPath("$.user.email").value("candidate@engineering.org"))
                .andExpect(jsonPath("$.user.fullName").value("Candidate User"))
                .andExpect(jsonPath("$.user.role").value("LEARNER"))
                .andReturn();

        JsonNode response = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = response.get("token").asText();

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("candidate@engineering.org"))
                .andExpect(jsonPath("$.role").value("LEARNER"));
    }

    @Test
    void returnsIdenticalFailureForWrongPasswordAndUnknownEmail() throws Exception {
        String wrongPasswordResponse = login("candidate@engineering.org", "wrong-password")
                .getResponse()
                .getContentAsString();
        String unknownEmailResponse = login("unknown@engineering.org", "wrong-password")
                .getResponse()
                .getContentAsString();

        assertThat(wrongPasswordResponse).isEqualTo(unknownEmailResponse);
    }

    @Test
    void rejectsMissingCredentialsWithoutDisclosingAccountState() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Authentication failed"))
                .andExpect(jsonPath("$.detail").value("The email address or password is incorrect."));
    }

    @Test
    void rejectsMissingAndMalformedBearerTokensWithProblemDetails() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Authentication required"));

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Authentication required"));
    }

    private MvcResult login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Authentication failed"))
                .andExpect(jsonPath("$.detail").value("The email address or password is incorrect."))
                .andReturn();
    }
}
