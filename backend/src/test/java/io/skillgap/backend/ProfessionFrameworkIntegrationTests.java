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
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.detail").value("Profession title already exists"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void cannotAssignArchivedSkillToProfession() throws Exception {
        // Create a new skill
        String skillResponse = mvc.perform(post("/api/v1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": "Deprecated Perl",
                      "category": "Legacy",
                      "description": "Old language"
                    }
                    """))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();

        // Extract ID (e.g. {"id":...})
        org.json.JSONObject json = new org.json.JSONObject(skillResponse);
        long skillId = json.getLong("id");

        // Archive the skill
        mvc.perform(patch("/api/v1/skills/" + skillId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\": false}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.active").value(false));

        // Attempt to assign archived skill to profession 1
        mvc.perform(post("/api/v1/jobs/1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"skillId\": " + skillId + ", \"targetLevel\": 3}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.detail").value(containsString("Cannot assign an archived skill")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void publicCareerResponsesExcludeArchivedLinkedSkills() throws Exception {
        String jobRes = mvc.perform(post("/api/v1/jobs")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "title": "Archived Skill Filtering Role",
                      "description": "Holds a skill that later gets archived",
                      "category": "Quality"
                    }
                    """))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();

        long jobId = new org.json.JSONObject(jobRes).getLong("id");

        String skillRes = mvc.perform(post("/api/v1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": "Temporary Skill For Archiving",
                      "category": "Cloud",
                      "description": "Will be archived"
                    }
                    """))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();

        long skillId = new org.json.JSONObject(skillRes).getLong("id");

        mvc.perform(post("/api/v1/jobs/" + jobId + "/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"skillId\": " + skillId + ", \"targetLevel\": 4}"))
            .andExpect(status().isCreated());

        mvc.perform(get("/api/v1/jobs/" + jobId))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Temporary Skill For Archiving")));

        // Archive the skill
        mvc.perform(patch("/api/v1/skills/" + skillId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\": false}"))
            .andExpect(status().isOk());

        mvc.perform(get("/api/v1/jobs/" + jobId))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Temporary Skill For Archiving"))));

        // Verify it STILL appears in admin job view
        mvc.perform(get("/api/v1/admin/jobs"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Temporary Skill For Archiving")));
    }
}
