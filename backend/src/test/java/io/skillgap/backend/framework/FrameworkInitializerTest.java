package io.skillgap.backend.framework;

import static org.assertj.core.api.Assertions.assertThat;

import io.skillgap.backend.catalog.repository.LearningResourceRepository;
import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.repository.JobRepository;
import io.skillgap.backend.framework.repository.RequirementRepository;
import io.skillgap.backend.framework.repository.SkillRepository;
import io.skillgap.backend.framework.service.FrameworkInitializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class FrameworkInitializerTest {

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private RequirementRepository requirementRepository;

    @Autowired
    private LearningResourceRepository resourceRepository;

    @Autowired
    private FrameworkInitializer frameworkInitializer;

    @Test
    @Transactional
    void seed_completesMissingBaselineWhenPartiallyPopulated() {
        requirementRepository.deleteAll();
        requirementRepository.flush();
        jobRepository.deleteAll();
        jobRepository.flush();
        resourceRepository.deleteAll();
        resourceRepository.flush();
        skillRepository.deleteAll();
        skillRepository.flush();

        jobRepository.saveAndFlush(new Job("Mobile Engineer", "Builds Flutter apps", "Mobile"));
        jobRepository.saveAndFlush(new Job("DevOps Engineer", "Pre-existing DevOps", "Platform"));

        assertThat(jobRepository.count()).isEqualTo(2);

        frameworkInitializer.seed(jobRepository, skillRepository, requirementRepository);

        // All 3 baseline professions must now be present (+ 1 custom = 4 jobs)
        assertThat(jobRepository.existsByTitleIgnoreCase("DevOps Engineer")).isTrue();
        assertThat(jobRepository.existsByTitleIgnoreCase("Cloud Architect")).isTrue();
        assertThat(jobRepository.existsByTitleIgnoreCase("Full-Stack Developer")).isTrue();
        assertThat(jobRepository.existsByTitleIgnoreCase("Mobile Engineer")).isTrue();
        assertThat(jobRepository.count()).isEqualTo(4);

        // Baseline skills must be present and linked
        Job cloudArchitect = jobRepository.findByIdWithSkills(
                jobRepository.findByTitleIgnoreCase("Cloud Architect").orElseThrow().getId()
        ).orElseThrow();
        assertThat(cloudArchitect.getSkills()).isNotEmpty();

        Job devOps = jobRepository.findByIdWithSkills(
                jobRepository.findByTitleIgnoreCase("DevOps Engineer").orElseThrow().getId()
        ).orElseThrow();
        assertThat(devOps.getSkills()).isNotEmpty();
    }
}
