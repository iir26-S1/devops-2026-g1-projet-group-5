package io.skillgap.backend.assessment;

import static org.assertj.core.api.Assertions.assertThat;

import io.skillgap.backend.assessment.domain.Question;
import io.skillgap.backend.assessment.repository.QuestionRepository;
import io.skillgap.backend.assessment.service.QuestionBankInitializer;
import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.repository.JobRepository;
import io.skillgap.backend.framework.repository.SkillRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles({"test", "local"})
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
@Transactional
class QuestionBankInitializerTest {

    @Autowired
    private JobRepository jobs;

    @Autowired
    private SkillRepository skills;

    @Autowired
    private QuestionRepository questions;

    @Autowired
    private QuestionBankInitializer initializer;

    @Test
    void run_seedsTwoValidQuestionsForEveryActiveCompetency() {
        Map<Long, Skill> activeCompetencies = new LinkedHashMap<>();
        for (Job job : jobs.findActiveWithSkills()) {
            job.getSkills().stream()
                .map(requirement -> requirement.getSkill())
                .filter(Skill::isActive)
                .forEach(skill -> activeCompetencies.putIfAbsent(skill.getId(), skill));
        }
        assertThat(activeCompetencies).isNotEmpty();

        for (Skill skill : activeCompetencies.values()) {
            var seededQuestions = questions.findAdminQuestions(skill.getId(), null);
            assertThat(seededQuestions).hasSize(2);
            assertThat(seededQuestions).allSatisfy(this::assertValidDemoQuestion);
        }

        long seededCount = questions.count();
        initializer.run();

        assertThat(questions.count()).isEqualTo(seededCount);
        for (Skill skill : activeCompetencies.values()) {
            assertThat(questions.countBySkillId(skill.getId())).isEqualTo(2);
        }
    }

    @Test
    void run_ignoresArchivedAndInactiveJobCompetencies() {
        questions.deleteAll();
        questions.flush();

        long activeJobId = jobs.findByTitleIgnoreCase("DevOps Engineer").orElseThrow().getId();
        var archivedSkill = activeCompetenciesForJob(activeJobId).values().iterator().next();
        archivedSkill.setActive(false);
        skills.saveAndFlush(archivedSkill);
        assertThat(skills.findById(archivedSkill.getId()).orElseThrow().isActive()).isFalse();

        var inactiveJob = jobs.findByTitleIgnoreCase("Cloud Architect").orElseThrow();
        inactiveJob.setActive(false);
        jobs.saveAndFlush(inactiveJob);

        initializer.run();

        assertThat(questions.countBySkillId(archivedSkill.getId())).isZero();
        assertThat(jobs.findActiveWithSkills())
            .extracting(Job::getTitle)
            .doesNotContain("Cloud Architect");
    }

    private Map<Long, Skill> activeCompetenciesForJob(Long jobId) {
        Job job = jobs.findByIdWithSkills(jobId).orElseThrow();
        Map<Long, Skill> competencies = new LinkedHashMap<>();
        job.getSkills().stream()
            .map(requirement -> requirement.getSkill())
            .filter(Skill::isActive)
            .forEach(skill -> competencies.putIfAbsent(skill.getId(), skill));
        return competencies;
    }

    private void assertValidDemoQuestion(Question question) {
        assertThat(question.getPrompt()).startsWith("Demo:");
        assertThat(question.getOptions()).hasSize(4).doesNotContainNull();
        assertThat(question.getCorrectOptionIndexes()).hasSize(1);
        assertThat(question.getExplanation()).isNotBlank();
    }
}
