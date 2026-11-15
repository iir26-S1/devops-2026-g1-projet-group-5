package io.skillgap.backend.assessment;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
class QuestionBankIntegrationTest {

    private static final String QUESTIONS = "/api/v1/admin/questions";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private SkillRepository skills;

    @Autowired
    private ObjectMapper mapper;

    private long skillId;

    @BeforeEach
    void findSeededSkill() {
        skillId = skills.findByNameIgnoreCase("Docker").orElseThrow().getId();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createAndUpdate_persistsOrderedChoicesAndFiltersBySkillAndDifficulty() throws Exception {
        ObjectNode request = question();
        long id = create(request);

        request.put("prompt", "Which command lists all containers?");
        request.put("difficulty", 4);
        request.put("correctOptionIndex", 2);
        request.put("explanation", "The -a option includes stopped containers.");
        request.putArray("options").add("docker images").add("docker run").add("docker ps -a").add("docker info");

        mvc.perform(put(QUESTIONS + "/{id}", id)
                .contentType(MediaType.APPLICATION_JSON).content(request.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.correctOptionIndex").value(2));

        mvc.perform(get(QUESTIONS + "/{id}", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.skillId").value(skillId))
            .andExpect(jsonPath("$.prompt").value("Which command lists all containers?"))
            .andExpect(jsonPath("$.difficulty").value(4))
            .andExpect(jsonPath("$.options[0]").value("docker images"))
            .andExpect(jsonPath("$.options[2]").value("docker ps -a"))
            .andExpect(jsonPath("$.options[3]").value("docker info"))
            .andExpect(jsonPath("$.correctOptionIndex").value(2))
            .andExpect(jsonPath("$.explanation").value("The -a option includes stopped containers."));

        mvc.perform(get(QUESTIONS).param("skillId", Long.toString(skillId)).param("difficulty", "4"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.id == " + id + ")]", hasSize(1)));

        mvc.perform(get(QUESTIONS).param("skillId", Long.toString(skillId)).param("difficulty", "2"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.id == " + id + ")]", hasSize(0)));

        long otherSkillId = skills.findByNameIgnoreCase("Kubernetes").orElseThrow().getId();
        mvc.perform(get(QUESTIONS).param("skillId", Long.toString(otherSkillId)).param("difficulty", "4"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.id == " + id + ")]", hasSize(0)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"skillId", "correctOptionIndex", "explanation"})
    @WithMockUser(roles = "ADMIN")
    void create_whenARequiredFieldIsMissing_returnsProblemDetails(String field) throws Exception {
        ObjectNode request = question();
        request.remove(field);
        assertInvalid(request);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void create_whenAnswerIsOutOfRangeOrChoicesDuplicate_returnsProblemDetails() throws Exception {
        ObjectNode request = question();
        assertInvalid(request.put("correctOptionIndex", 4));
        request.put("correctOptionIndex", 0);
        request.putArray("options").add("docker ps").add(" docker ps ").add("docker run").add("docker build");
        assertInvalid(request);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void invalidUpdate_leavesTheSavedQuestionIntact() throws Exception {
        ObjectNode request = question();
        long id = create(request);
        request.put("prompt", "This edit must not be saved.");
        request.put("skillId", Long.MAX_VALUE);

        mvc.perform(put(QUESTIONS + "/{id}", id)
                .contentType(MediaType.APPLICATION_JSON).content(request.toString()))
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mvc.perform(get(QUESTIONS + "/{id}", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.prompt").value(question().get("prompt").asText()))
            .andExpect(jsonPath("$.skillId").value(skillId));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void create_whenSkillIsArchived_returnsBadRequest() throws Exception {
        Skill archived = new Skill("Archived assessment fixture", "Test", null);
        archived.setActive(false);
        long archivedId = skills.save(archived).getId();

        assertInvalid(question().put("skillId", archivedId));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void list_whenDifficultyIsOutsideTheScale_returnsProblemDetails() throws Exception {
        mvc.perform(get(QUESTIONS).param("difficulty", "6"))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(roles = "LEARNER")
    void learnerCannotReadAnswerKeysOrCreateQuestions() throws Exception {
        mvc.perform(get(QUESTIONS))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.correctOptionIndex").doesNotExist());
        mvc.perform(post(QUESTIONS).contentType(MediaType.APPLICATION_JSON).content(question().toString()))
            .andExpect(status().isForbidden());
    }

    @Test
    void list_whenUnauthenticated_returnsUnauthorized() throws Exception {
        mvc.perform(get(QUESTIONS))
            .andExpect(status().isUnauthorized());
    }

    private long create(ObjectNode request) throws Exception {
        String response = mvc.perform(post(QUESTIONS)
                .contentType(MediaType.APPLICATION_JSON).content(request.toString()))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.options", hasSize(4)))
            .andReturn().getResponse().getContentAsString();
        return mapper.readTree(response).get("id").asLong();
    }

    private void assertInvalid(ObjectNode request) throws Exception {
        mvc.perform(post(QUESTIONS).contentType(MediaType.APPLICATION_JSON).content(request.toString()))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(400));
    }

    private ObjectNode question() {
        ObjectNode request = mapper.createObjectNode();
        request.put("skillId", skillId);
        request.put("prompt", "Which command lists running containers?");
        request.put("difficulty", 2);
        request.putArray("options").add("docker ps").add("docker build").add("docker run").add("docker images");
        request.put("correctOptionIndex", 0);
        request.put("explanation", "Docker ps lists running containers.");
        return request;
    }
}
