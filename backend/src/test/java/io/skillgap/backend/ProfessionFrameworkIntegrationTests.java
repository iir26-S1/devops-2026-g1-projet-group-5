package io.skillgap.backend;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfessionFrameworkIntegrationTests {

    @Autowired
    private MockMvc mvc;

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCreatesProfession() throws Exception {
        mvc.perform(post("/api/v1/jobs")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "title": "QA Engineer",
                      "description": "Tests",
                      "category": "Quality"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.title").value("QA Engineer"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void invalidTargetLevelsAreRejected() throws Exception {
        for (int level : new int[]{0, 6}) {
            mvc.perform(post("/api/v1/jobs/1/skills")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"skillId\":1,\"targetLevel\":" + level + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        }
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void skillsCanBeAssignedToSeededProfession() throws Exception {
        mvc.perform(get("/api/v1/jobs/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.skills[0].targetLevel").isNumber());
    }

    @Test
    void seededCatalogIsPublic() throws Exception {
        mvc.perform(get("/api/v1/jobs"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("DevOps Engineer")));

        mvc.perform(get("/api/v1/jobs/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.skills").isArray());

        mvc.perform(get("/api/v1/skills"))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "LEARNER")
    void learnerCannotModifyFramework() throws Exception {
        mvc.perform(post("/api/v1/jobs")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"No\",\"category\":\"No\"}"))
            .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void missingProfessionReturnsProblemDetail() throws Exception {
        mvc.perform(get("/api/v1/jobs/99999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void patchWithEmptyBodyFailsValidation() throws Exception {
        mvc.perform(patch("/api/v1/jobs/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateToExistingTitleReturnsConflict() throws Exception {
        mvc.perform(put("/api/v1/jobs/2")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "title": "DevOps Engineer",
                      "description": "Duplicate title attempt",
                      "category": "Platform"
                    }
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
    }
}
