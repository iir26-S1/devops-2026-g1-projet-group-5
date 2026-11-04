package io.skillgap.backend.framework.service;

import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.domain.JobSkillRequirement;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.repository.JobRepository;
import io.skillgap.backend.framework.repository.RequirementRepository;
import io.skillgap.backend.framework.repository.SkillRepository;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.Transactional;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class FrameworkInitializer {

    @Bean
    CommandLineRunner seedFramework(
        JobRepository jobs,
        SkillRepository skills,
        RequirementRepository links
    ) {
        return args -> seed(jobs, skills, links);
    }

    @Transactional
    public void seed(JobRepository jobs, SkillRepository skills, RequirementRepository links) {
        if (jobs.count() > 0) {
            log.info("Framework database already initialized with {} professions; skipping seed.", jobs.count());
            return;
        }

        log.info("Initializing baseline engineering roles and competencies framework...");
        seedJob(
            jobs, skills, links,
            "DevOps Engineer",
            "Platform",
            "Automates software delivery and operates reliable infrastructure.",
            Map.of(
                "Docker", 4,
                "Kubernetes", 4,
                "CI/CD Pipelines", 4,
                "Linux Administration", 3,
                "Terraform", 4
            )
        );

        seedJob(
            jobs, skills, links,
            "Cloud Architect",
            "Infrastructure",
            "Designs secure, scalable, and cost-aware cloud platforms.",
            Map.of(
                "Cloud Infrastructure", 5,
                "Networking & Security", 4,
                "Microservices Architecture", 4,
                "Cost Optimization", 3,
                "Kubernetes", 3
            )
        );

        seedJob(
            jobs, skills, links,
            "Full-Stack Developer",
            "Application",
            "Builds and maintains client and server applications.",
            Map.of(
                "Java / Spring Boot", 4,
                "Angular / TypeScript", 4,
                "Relational Databases / SQL", 3,
                "REST API Design", 4,
                "Git & Testing", 4
            )
        );
        log.info("Framework seeding completed successfully.");
    }

    private void seedJob(
        JobRepository jobs,
        SkillRepository skills,
        RequirementRepository links,
        String title,
        String category,
        String description,
        Map<String, Integer> requirements
    ) {
        Job job = jobs.findByTitleIgnoreCase(title)
            .orElseGet(() -> jobs.save(new Job(title, description, category)));

        for (Map.Entry<String, Integer> entry : requirements.entrySet()) {
            Skill skill = skills.findByNameIgnoreCase(entry.getKey())
                .orElseGet(() -> skills.save(new Skill(entry.getKey(), category, "Core competency: " + entry.getKey())));

            if (!links.existsByJobIdAndSkillId(job.getId(), skill.getId())) {
                links.save(new JobSkillRequirement(job, skill, entry.getValue()));
            }
        }
    }
}
