package io.skillgap.backend.assessment;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.repository.SkillRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "ADMIN")
class QuestionBankIntegrationTest {

    private static final String QUESTIONS = "/api/v1/admin/questions";
    private static final String QUESTION = QUESTIONS + "/{id}";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired SkillRepository skills;
    @Autowired JdbcTemplate jdbc;

    @Test
    void createsMultiAnswerQuestionAndReadsAndFiltersTheSavedEdit() throws Exception {
        var request = question();
        var result = mvc.perform(post(QUESTIONS).contentType(MediaType.APPLICATION_JSON).content(request.toString()))
            .andExpect(status().isCreated()).andReturn();
        long id = mapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
        assertEquals(List.of(0, 2), jdbc.queryForList("""
            select option_index from assessment_question_options
            where question_id = ? and is_correct order by option_index
            """, Integer.class, id));
        mvc.perform(get(QUESTION, id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.options", contains("docker ps", "docker build", "docker run", "docker images")))
            .andExpect(jsonPath("$.correctOptionIndexes", contains(0, 2)));

        request.put("difficulty", 4).putArray("correctOptionIndexes").add(1);
        mvc.perform(put(QUESTION, id).contentType(MediaType.APPLICATION_JSON).content(request.toString()))
            .andExpect(status().isOk());
        mvc.perform(get(QUESTION, id))
            .andExpect(jsonPath("$.difficulty").value(4))
            .andExpect(jsonPath("$.correctOptionIndexes", contains(1)));

        String matchingId = "$[?(@.id == " + id + ")]";
        String skillId = request.get("skillId").asText();
        mvc.perform(get(QUESTIONS).param("skillId", skillId).param("difficulty", "4"))
            .andExpect(jsonPath(matchingId, hasSize(1)));
        mvc.perform(get(QUESTIONS).param("skillId", skillId).param("difficulty", "2"))
            .andExpect(jsonPath(matchingId, hasSize(0)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"skillId", "correctOptionIndexes", "explanation"})
    void rejectsMissingRequiredFields(String field) throws Exception {
        var request = question();
        request.remove(field);
        assertInvalid(request);
    }

    @Test
    void rejectsInvalidChoicesAndArchivedSkills() throws Exception {
        var request = question();
        request.putArray("correctOptionIndexes").add(4);
        assertInvalid(request);
        request.putArray("correctOptionIndexes").add(0).add(0);
        assertInvalid(request);
        request.putArray("correctOptionIndexes");
        assertInvalid(request);
        request.putArray("correctOptionIndexes").add(0);
        request.putArray("options").add("docker ps").add(" docker ps ").add("docker run").add("docker build");
        assertInvalid(request);
        var archived = new Skill("Archived assessment fixture", "Test", null);
        archived.setActive(false);
        assertInvalid(question().put("skillId", skills.save(archived).getId()));
    }

    @Test
    @WithMockUser(roles = "LEARNER")
    void forbidsLearnerAccessToTheQuestionBank() throws Exception {
        mvc.perform(get(QUESTIONS)).andExpect(status().isForbidden())
            .andExpect(jsonPath("$.correctOptionIndexes").doesNotExist());
        mvc.perform(post(QUESTIONS).contentType(MediaType.APPLICATION_JSON).content(question().toString()))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithAnonymousUser
    void requiresAuthentication() throws Exception {
        mvc.perform(get(QUESTIONS)).andExpect(status().isUnauthorized());
    }

    private void assertInvalid(ObjectNode request) throws Exception {
        mvc.perform(post(QUESTIONS).contentType(MediaType.APPLICATION_JSON).content(request.toString()))
            .andExpect(status().isBadRequest()).andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    private ObjectNode question() {
        long skillId = skills.findByNameIgnoreCase("Docker").orElseThrow().getId();
        var request = mapper.createObjectNode().put("skillId", skillId).put("difficulty", 2)
            .put("prompt", "Which of these commands work with containers?").put("explanation", "These commands work with containers.");
        request.putArray("options").add("docker ps").add("docker build").add("docker run").add("docker images");
        request.putArray("correctOptionIndexes").add(2).add(0);
        return request;
    }
}
