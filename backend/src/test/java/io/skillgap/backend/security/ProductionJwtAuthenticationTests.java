package io.skillgap.backend.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.config.jwt.JwtTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductionJwtAuthenticationTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void adminBearerJwtAllowsAccessToProtectedAdminEndpoint() throws Exception {
        String adminToken = jwtTokenService.generateToken("admin@skillgap.io", "ADMIN");

        mvc.perform(get("/api/v1/admin/jobs")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk());
    }

    @Test
    void learnerBearerJwtIsForbiddenOnProtectedAdminEndpoint() throws Exception {
        String learnerToken = jwtTokenService.generateToken("learner@skillgap.io", "LEARNER");

        mvc.perform(get("/api/v1/admin/jobs")
                .header("Authorization", "Bearer " + learnerToken))
            .andExpect(status().isForbidden());
    }

    @Test
    void invalidBearerJwtReturnsUnauthorized() throws Exception {
        mvc.perform(get("/api/v1/admin/jobs")
                .header("Authorization", "Bearer invalid.jwt.token"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredBearerJwtReturnsUnauthorized() throws Exception {
        String expiredToken = jwtTokenService.generateToken("admin@skillgap.io", "ADMIN", -1000);

        mvc.perform(get("/api/v1/admin/jobs")
                .header("Authorization", "Bearer " + expiredToken))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void productionDatabaseUserLoadsWithAdminRole() {
        String email = "prod-admin@skillgap.io";
        userAccountRepository.save(new UserAccount(
                email,
                passwordEncoder.encode("supersecret"),
                "Prod Admin",
                UserRole.ADMIN
        ));

        UserDetails userDetails = userDetailsService.loadUserByUsername(email);
        assertThat(userDetails.getUsername()).isEqualTo(email);
        assertThat(userDetails.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_ADMIN");
    }
}

