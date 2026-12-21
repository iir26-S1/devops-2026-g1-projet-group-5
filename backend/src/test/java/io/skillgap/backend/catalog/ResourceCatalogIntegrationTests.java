package io.skillgap.backend.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.skillgap.backend.framework.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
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
class ResourceCatalogIntegrationTests {

    private static final String CREATED_URL = "https://example.org/catalog-integration-resource";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private Long skillId;

    @BeforeEach
    void resolveSkill() {
        skillId = skillRepository.findByNameIgnoreCase("Docker").orElseThrow().getId();
    }

    private String body(String url) {
        return body("Integration Resource", url);
    }

    private String body(String title, String url) {
        return """
            {
              "title": "%s",
              "url": "%s",
              "provider": "Example Org",
              "description": "Created by an integration test",
              "type": "ARTICLE",
              "difficulty": "BEGINNER",
              "language": "en",
              "accessType": "FREE",
              "estimatedHours": 3,
              "targetSkillIds": [%d]
            }
            """.formatted(title, url, skillId);
    }

    @Test
    void anonymousVisitorListsActiveResources() throws Exception {
        mvc.perform(get("/api/v1/resources"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.totalElements").isNumber());
        assertThat(catalogContains("/api/v1/resources", "https://docs.docker.com/get-started")).isTrue();
    }

    private boolean catalogContains(String endpoint, String url) throws Exception {
        int page = 0;
        while (true) {
            String body = mvc.perform(get(endpoint).param("page", Integer.toString(page)).param("size", "100"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray())
                    .andReturn().getResponse().getContentAsString();
            JsonNode result = objectMapper.readTree(body);
            for (JsonNode resource : result.get("content")) {
                if (url.equals(resource.get("url").asText())) {
                    return true;
                }
            }
            if (++page >= result.get("totalPages").asInt()) {
                return false;
            }
        }
    }

    @Test
    void anonymousCreateIsRejected() throws Exception {
        mvc.perform(post("/api/v1/resources")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(CREATED_URL)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "LEARNER")
    void learnerCannotCreateResource() throws Exception {
        mvc.perform(post("/api/v1/resources")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(CREATED_URL)))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "LEARNER")
    void learnerCannotListAdminResources() throws Exception {
        mvc.perform(get("/api/v1/admin/resources"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCreatesAndReadsBackResource() throws Exception {
        mvc.perform(post("/api/v1/resources")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(CREATED_URL)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.title").value("Integration Resource"))
            .andExpect(jsonPath("$.url").value(CREATED_URL))
            .andExpect(jsonPath("$.language").value("en"))
            .andExpect(jsonPath("$.active").value(true))
            .andExpect(jsonPath("$.verificationDate").isNotEmpty())
            .andExpect(jsonPath("$.skills[0].skillId").value(skillId))
            .andExpect(jsonPath("$.skills[0].name").value("Docker"));

        assertThat(catalogContains("/api/v1/resources", CREATED_URL)).isTrue();
        assertThat(catalogContains("/api/v1/admin/resources", CREATED_URL)).isTrue();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void duplicateUrlIsRejected() throws Exception {
        mvc.perform(post("/api/v1/resources")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("https://docs.docker.com/get-started/")))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void nonHttpUrlIsRejected() throws Exception {
        mvc.perform(post("/api/v1/resources")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("ftp://example.org/resource")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void unknownSkillIsRejected() throws Exception {
        mvc.perform(post("/api/v1/resources")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "title": "Orphan Resource",
                      "url": "https://example.org/orphan-resource",
                      "provider": "Example Org",
                      "type": "ARTICLE",
                      "difficulty": "BEGINNER",
                      "language": "en",
                      "accessType": "FREE",
                      "estimatedHours": 2,
                      "targetSkillIds": [999999]
                    }
                    """))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void missingTargetSkillsIsRejected() throws Exception {
        mvc.perform(post("/api/v1/resources")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "title": "Unlinked Resource",
                      "url": "https://example.org/unlinked-resource",
                      "provider": "Example Org",
                      "type": "ARTICLE",
                      "difficulty": "BEGINNER",
                      "language": "en",
                      "accessType": "FREE",
                      "estimatedHours": 2,
                      "targetSkillIds": []
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void archivingResourceHidesItFromPublicCatalog() throws Exception {
        String createResponse = mvc.perform(post("/api/v1/resources")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("https://example.org/archivable-resource")))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();

        long id = objectMapper.readTree(createResponse).get("id").asLong();

        mvc.perform(patch("/api/v1/resources/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\":false}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.active").value(false));

        assertThat(catalogContains("/api/v1/resources", "https://example.org/archivable-resource")).isFalse();
        assertThat(catalogContains("/api/v1/admin/resources", "https://example.org/archivable-resource")).isTrue();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updatingMissingResourceReturnsNotFound() throws Exception {
        mvc.perform(put("/api/v1/resources/999999")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("https://example.org/missing-resource")))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void resourcesArePagedWithRequestedSize() throws Exception {
        mvc.perform(get("/api/v1/resources").param("page", "0").param("size", "2"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.number").value(0))
            .andExpect(jsonPath("$.size").value(2))
            .andExpect(jsonPath("$.content.length()").value(2))
            .andExpect(jsonPath("$.totalElements").isNumber())
            .andExpect(jsonPath("$.totalPages").isNumber())
            .andExpect(jsonPath("$.first").value(true));
    }

    @Test
    void resourcesAcceptMaximumPageSize() throws Exception {
        mvc.perform(get("/api/v1/resources").param("size", "100"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void resourcesRejectPageSizeAboveMaximum() throws Exception {
        mvc.perform(get("/api/v1/resources").param("size", "101"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void resourcesRejectZeroPageSize() throws Exception {
        mvc.perform(get("/api/v1/resources").param("size", "0"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void resourcesRejectNegativePageIndex() throws Exception {
        mvc.perform(get("/api/v1/resources").param("page", "-1"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void resourcesAreSortedByRequestedProperty() throws Exception {
        String ascendingTitle = firstResourceTitle("title,asc");
        String descendingTitle = firstResourceTitle("title,desc");

        assertThat(ascendingTitle).isNotEqualTo(descendingTitle);
    }

    @Test
    void resourcesRejectUnsupportedSortProperty() throws Exception {
        mvc.perform(get("/api/v1/resources").param("sort", "unknownField,asc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminResourcesArePaged() throws Exception {
        mvc.perform(get("/api/v1/admin/resources").param("page", "0").param("size", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.number").value(0))
            .andExpect(jsonPath("$.size").value(1))
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.totalElements").isNumber());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminResourcesEnforcePageSizeMaximum() throws Exception {
        mvc.perform(get("/api/v1/admin/resources").param("size", "100"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.size").value(100));

        mvc.perform(get("/api/v1/admin/resources").param("size", "101"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminSearchMatchesTitleProviderAndCompetencies() throws Exception {
        JsonNode page = adminPage("search", "kubernetes");

        assertThat(page.get("content")).isNotEmpty();
        for (JsonNode resource : page.get("content")) {
            String haystack = (
                resource.get("title").asText()
                    + " " + resource.get("provider").asText()
                    + " " + resource.get("description").asText()
                    + " " + resource.get("skills").toString()
            ).toLowerCase();
            assertThat(haystack).contains("kubernetes");
        }
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminSearchIsCaseInsensitive() throws Exception {
        JsonNode lower = adminPage("search", "docker");
        JsonNode upper = adminPage("search", "DOCKER");

        assertThat(upper.get("totalElements").asLong()).isEqualTo(lower.get("totalElements").asLong());
        assertThat(upper.get("totalElements").asLong()).isPositive();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminSearchTreatsLikeWildcardsAsLiteralCharacters() throws Exception {
        createResource("Wildcard percent probe 100% item", "https://example.org/wildcard-percent-literal");
        createResource("Wildcard percent probe 100X item", "https://example.org/wildcard-percent-other");
        createResource("Wildcard underscore probe under_score item", "https://example.org/wildcard-underscore-literal");
        createResource("Wildcard underscore probe underXscore item", "https://example.org/wildcard-underscore-other");

        JsonNode percentResults = adminPage("search", "percent probe 100%");
        JsonNode underscoreResults = adminPage("search", "underscore probe under_score");

        assertThat(percentResults.get("totalElements").asLong()).isEqualTo(1);
        assertThat(percentResults.get("content").get(0).get("title").asText())
            .isEqualTo("Wildcard percent probe 100% item");
        assertThat(underscoreResults.get("totalElements").asLong()).isEqualTo(1);
        assertThat(underscoreResults.get("content").get(0).get("title").asText())
            .isEqualTo("Wildcard underscore probe under_score item");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminTypeFilterRestrictsResults() throws Exception {
        JsonNode page = adminPage("type", "COURSE");

        assertThat(page.get("content")).isNotEmpty();
        for (JsonNode resource : page.get("content")) {
            assertThat(resource.get("type").asText()).isEqualTo("COURSE");
        }
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminDifficultyFilterRestrictsResults() throws Exception {
        mvc.perform(post("/api/v1/resources")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "title": "Advanced Filtering Resource",
                      "url": "https://example.org/filter-advanced-resource",
                      "provider": "Example Org",
                      "description": "Advanced difficulty fixture",
                      "type": "WORKSHOP",
                      "difficulty": "ADVANCED",
                      "language": "en",
                      "accessType": "FREE",
                      "estimatedHours": 4,
                      "targetSkillIds": [%d]
                    }
                    """.formatted(skillId)))
            .andExpect(status().isCreated());

        JsonNode page = adminPage("difficulty", "ADVANCED");

        assertThat(page.get("content")).isNotEmpty();
        for (JsonNode resource : page.get("content")) {
            assertThat(resource.get("difficulty").asText()).isEqualTo("ADVANCED");
        }
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminActiveFilterReturnsArchivedRecordsOnly() throws Exception {
        String createResponse = mvc.perform(post("/api/v1/resources")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("https://example.org/filter-archived-resource")))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();

        long id = objectMapper.readTree(createResponse).get("id").asLong();

        mvc.perform(patch("/api/v1/resources/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\":false}"))
            .andExpect(status().isOk());

        JsonNode page = adminPage("active", "false");

        assertThat(page.get("content")).isNotEmpty();
        for (JsonNode resource : page.get("content")) {
            assertThat(resource.get("active").asBoolean()).isFalse();
        }
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminSearchWithoutMatchReturnsEmptyPage() throws Exception {
        JsonNode page = adminPage("search", "no-resource-can-match-this-term");

        assertThat(page.get("content")).isEmpty();
        assertThat(page.get("totalElements").asLong()).isZero();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminUnknownTypeFilterReturnsProblemDetail() throws Exception {
        mvc.perform(get("/api/v1/admin/resources").param("type", "WEBINAR"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    private JsonNode adminPage(String parameter, String value) throws Exception {
        String payload = mvc.perform(get("/api/v1/admin/resources")
                .param("page", "0")
                .param("size", "50")
                .param(parameter, value))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

        return objectMapper.readTree(payload);
    }

    private void createResource(String title, String url) throws Exception {
        mvc.perform(post("/api/v1/resources")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(title, url)))
            .andExpect(status().isCreated());
    }

    private String firstResourceTitle(String sort) throws Exception {
        String body = mvc.perform(get("/api/v1/resources")
                .param("page", "0")
                .param("size", "1")
                .param("sort", sort))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

        return objectMapper.readTree(body)
            .get("content")
            .get(0)
            .get("title")
            .asText();
    }
}
