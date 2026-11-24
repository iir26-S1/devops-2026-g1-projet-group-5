package io.skillgap.backend.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.repository.AdministrativeAuditLogRepository;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.authentication.security.JwtTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccessGovernanceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private AdministrativeAuditLogRepository auditLogRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private UserAccount administrator;
    private UserAccount learner;
    private String administratorToken;

    @BeforeEach
    void setUp() {
        auditLogRepository.deleteAll();
        userAccountRepository.deleteAll();
        administrator = userAccountRepository.save(new UserAccount(
                "governance-admin@skillgap.io", "password", "Governance Admin", UserRole.ADMIN));
        learner = userAccountRepository.save(new UserAccount(
                "governance-learner@skillgap.io", "password", "Governance Learner", UserRole.LEARNER));
        administratorToken = jwtTokenService.createToken(administrator);
    }

    @Test
    void administratorListsAndFiltersUsers() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users")
                        .param("search", "learner")
                        .param("role", "LEARNER")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + administratorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.content[0].id").value(learner.getId()))
                .andExpect(jsonPath("$.content[0].version").isNumber());
    }

    @Test
    void invalidPaginationIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users")
                        .param("size", "101")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + administratorToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void roleChangeUpdatesSecurityVersionAndWritesIdentitySnapshot() throws Exception {
        String learnerToken = jwtTokenService.createToken(learner);

        mockMvc.perform(put("/api/v1/admin/users/{id}/role", learner.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + administratorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\",\"expectedVersion\":" + learner.getVersion() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));

        UserAccount updated = userAccountRepository.findById(learner.getId()).orElseThrow();
        assertThat(updated.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(updated.getSecurityVersion()).isEqualTo(1);
        assertThat(auditLogRepository.findAll()).singleElement().satisfies(log -> {
            assertThat(log.getAdministratorId()).isEqualTo(administrator.getId());
            assertThat(log.getAdministratorEmail()).isEqualTo("governance-admin@skillgap.io");
            assertThat(log.getTargetUserId()).isEqualTo(learner.getId());
            assertThat(log.getPreviousRole()).isEqualTo(UserRole.LEARNER);
            assertThat(log.getNewRole()).isEqualTo(UserRole.ADMIN);
        });

        mockMvc.perform(get("/api/v1/admin/audit-logs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + administratorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.content[0].administratorId").value(administrator.getId()))
                .andExpect(jsonPath("$.content[0].targetUserId").value(learner.getId()))
                .andExpect(jsonPath("$.content[0].newRole").value("ADMIN"));

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + learnerToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("/problems/session-invalidated"))
                .andExpect(jsonPath("$.detail").value(
                        "Your access permissions changed. Sign in again to continue."));
    }

    @Test
    void selfElevationAndSelfDemotionAreForbidden() throws Exception {
        mockMvc.perform(put("/api/v1/admin/users/{id}/role", administrator.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + administratorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"LEARNER\",\"expectedVersion\":" + administrator.getVersion() + "}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Access is denied."));

        assertThat(auditLogRepository.count()).isZero();
    }

    @Test
    void excessivelyLongSearchQueryIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users")
                        .param("search", "a".repeat(121))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + administratorToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Search query must not exceed 120 characters"));
    }

    @Test
    void staleAndNoOpRoleChangesConflictWithoutAudit() throws Exception {
        mockMvc.perform(put("/api/v1/admin/users/{id}/role", learner.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + administratorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\",\"expectedVersion\":999}"))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/v1/admin/users/{id}/role", learner.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + administratorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"LEARNER\",\"expectedVersion\":" + learner.getVersion() + "}"))
                .andExpect(status().isConflict());

        assertThat(auditLogRepository.count()).isZero();
    }

    @Test
    void learnerCannotUseGovernanceEndpoints() throws Exception {
        String learnerToken = jwtTokenService.createToken(learner);
        mockMvc.perform(get("/api/v1/admin/audit-logs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + learnerToken))
                .andExpect(status().isForbidden());
    }
}
