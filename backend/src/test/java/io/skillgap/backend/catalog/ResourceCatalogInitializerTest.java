package io.skillgap.backend.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.skillgap.backend.catalog.domain.LearningResource;
import io.skillgap.backend.catalog.repository.LearningResourceRepository;
import io.skillgap.backend.catalog.service.ResourceCatalogInitializer;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.repository.RequirementRepository;
import io.skillgap.backend.framework.repository.SkillRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class ResourceCatalogInitializerTest {

    @Autowired
    private LearningResourceRepository resources;

    @Autowired
    private SkillRepository skills;

    @Autowired
    private RequirementRepository requirements;

    @Autowired
    private ResourceCatalogInitializer initializer;

    @Test
    @Transactional
    void startupSeedsBaselineCatalog() {
        assertThat(resources.count()).isEqualTo(336);

        LearningResource terraform = resources
            .findByUrlIgnoreCase("https://developer.hashicorp.com/terraform/tutorials")
            .orElseThrow();
        assertThat(terraform.getTitle()).isEqualTo("HashiCorp Terraform Tutorials");
        assertThat(terraform.getProvider()).isEqualTo("HashiCorp");
        assertThat(terraform.getEstimatedHours()).isEqualTo(8);
        assertThat(terraform.isActive()).isTrue();
        assertThat(terraform.getVerificationDate()).isNotNull();
        assertThat(terraform.getSkills())
            .extracting(Skill::getName)
            .containsExactlyInAnyOrder("Terraform", "Cloud Infrastructure");
    }

    @Test
    @Transactional
    void rerunningSeederIsIdempotent() {
        long before = resources.count();
        LearningResource course = resources.findByCatalogCourseIdIn(List.of("80")).getFirst();
        course.setActive(false);
        course.setDescription("Edited by administrator");
        resources.flush();

        initializer.run();

        assertThat(resources.count()).isEqualTo(before).isEqualTo(336);
        LearningResource preserved = resources.findByCatalogCourseIdIn(List.of("80")).getFirst();
        assertThat(preserved.getId()).isEqualTo(course.getId());
        assertThat(preserved.isActive()).isFalse();
        assertThat(preserved.getDescription()).isEqualTo("Edited by administrator");
    }

    @Test
    @Transactional
    void seederFailsExplicitlyWhenReferencedSkillIsMissing() {
        resources.deleteAll();
        resources.flush();
        requirements.deleteAll();
        requirements.flush();
        skills.deleteAll();
        skills.flush();

        assertThatThrownBy(() -> initializer.run())
            .isInstanceOf(EntityNotFoundException.class)
            .hasMessageContaining("Docker");
    }

    @Test
    @Transactional
    void everySeededResourceIsLinkedToAtLeastOneSkill() {
        List<LearningResource> all = resources.findAll();

        assertThat(all).hasSize(336);
        assertThat(all).allSatisfy(resource -> assertThat(resource.getSkills()).isNotEmpty());
    }
}
