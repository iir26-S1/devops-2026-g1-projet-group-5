package io.skillgap.backend.catalog.service;

import com.univocity.parsers.common.record.Record;
import com.univocity.parsers.csv.CsvParser;
import com.univocity.parsers.csv.CsvParserSettings;
import io.skillgap.backend.catalog.domain.LearningResource;
import io.skillgap.backend.catalog.domain.ResourceAccessType;
import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import io.skillgap.backend.catalog.domain.ResourceType;
import io.skillgap.backend.catalog.repository.LearningResourceRepository;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.service.FrameworkService;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class ResourceCatalogInitializer implements CommandLineRunner {

    private final LearningResourceRepository resources;
    private final FrameworkService framework;

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Ensuring baseline learning resource catalog is initialized...");
        int created = 0;
        created += seed(
            "Docker Getting Started Guide",
            "https://docs.docker.com/get-started",
            "Docker Inc.",
            "Official introduction to images, containers, and the Docker workflow.",
            ResourceType.DOCUMENTATION,
            ResourceDifficulty.BEGINNER,
            "en",
            ResourceAccessType.FREE,
            6,
            List.of("Docker")
        );
        created += seed(
            "Kubernetes Basics",
            "https://kubernetes.io/docs/tutorials/kubernetes-basics",
            "Cloud Native Computing Foundation",
            "Interactive tutorial covering pods, deployments, and services.",
            ResourceType.DOCUMENTATION,
            ResourceDifficulty.BEGINNER,
            "en",
            ResourceAccessType.FREE,
            4,
            List.of("Kubernetes")
        );
        created += seed(
            "HashiCorp Terraform Tutorials",
            "https://developer.hashicorp.com/terraform/tutorials",
            "HashiCorp",
            "Hands-on tracks for provisioning and managing infrastructure as code.",
            ResourceType.COURSE,
            ResourceDifficulty.INTERMEDIATE,
            "en",
            ResourceAccessType.FREE,
            8,
            List.of("Terraform", "Cloud Infrastructure")
        );
        created += seed(
            "GitLab CI/CD Pipeline Documentation",
            "https://docs.gitlab.com/ee/ci",
            "GitLab",
            "Reference for pipeline configuration, runners, and deployment jobs.",
            ResourceType.DOCUMENTATION,
            ResourceDifficulty.INTERMEDIATE,
            "en",
            ResourceAccessType.FREE,
            5,
            List.of("CI/CD Pipelines")
        );
        created += seed(
            "Spring Boot Reference Documentation",
            "https://docs.spring.io/spring-boot/index.html",
            "VMware Tanzu",
            "Complete reference for building production services with Spring Boot.",
            ResourceType.DOCUMENTATION,
            ResourceDifficulty.INTERMEDIATE,
            "en",
            ResourceAccessType.FREE,
            10,
            List.of("Java / Spring Boot", "REST API Design")
        );
        created += seed(
            "Angular Learn Tutorial",
            "https://angular.dev/tutorials/learn-angular",
            "Google",
            "Guided tutorial building a typed Angular application step by step.",
            ResourceType.COURSE,
            ResourceDifficulty.BEGINNER,
            "en",
            ResourceAccessType.FREE,
            6,
            List.of("Angular / TypeScript")
        );
        log.info("Learning resource catalog seeding completed: {} created, {} already present", created, 6 - created);
        importCourses();
    }

    private void importCourses() {
        CsvParserSettings settings = new CsvParserSettings();
        settings.setHeaderExtractionEnabled(true);
        settings.setLineSeparatorDetectionEnabled(true);
        List<Record> courses;
        try (var input = new ClassPathResource("enriched_catalog.csv").getInputStream()) {
            courses = new CsvParser(settings).parseAllRecords(input, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read the recommendation catalog", exception);
        }

        List<String> ids = courses.stream().map(row -> row.getString("id")).toList();
        List<String> urls = courses.stream().map(row -> row.getString("url")).toList();
        if (ids.isEmpty() || ids.contains(null) || urls.contains(null)
                || ids.stream().distinct().count() != ids.size() || urls.stream().distinct().count() != urls.size()) {
            throw new IllegalStateException("Recommendation catalog requires unique course IDs and URLs");
        }
        Map<String, LearningResource> byId = new HashMap<>();
        Map<String, LearningResource> byUrl = new HashMap<>();
        for (LearningResource resource : resources.findByCatalogCourseIdInOrUrlIn(ids, urls)) {
            byId.put(resource.getCatalogCourseId(), resource);
            byUrl.put(resource.getUrl(), resource);
        }
        Map<String, Skill> skills = new HashMap<>();
        for (Record course : courses) {
            String id = course.getString("id");
            String url = course.getString("url");
            LearningResource existing = byUrl.get(url);
            if (byId.containsKey(id)) {
                if (byId.get(id) != existing) {
                    log.warn("Catalog course {} has a changed URL, preserving the stored resource", id);
                }
                continue;
            }
            if (existing != null) {
                if (existing.getCatalogCourseId() != null) {
                    throw new IllegalStateException("Catalog URL already belongs to another course for " + id);
                }
                existing.setCatalogCourseId(id);
                continue;
            }
            Set<Skill> targets = Arrays.stream(course.getString("target_skills").split(";"))
                    .map(String::trim)
                    .map(name -> skills.computeIfAbsent(name, framework::requireSkillByName))
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            LearningResource resource = new LearningResource(
                    course.getString("title"), url, course.getString("provider"), course.getString("description"),
                    ResourceType.valueOf(course.getString("type")), ResourceDifficulty.valueOf(course.getString("difficulty")),
                    "und", ResourceAccessType.valueOf(course.getString("access_type")), course.getInt("estimated_hours"),
                    targets);
            resource.setCatalogCourseId(id);
            resources.save(resource);
        }
    }

    private int seed(
        String title,
        String url,
        String provider,
        String description,
        ResourceType type,
        ResourceDifficulty difficulty,
        String language,
        ResourceAccessType accessType,
        int estimatedHours,
        List<String> skillNames
    ) {
        if (resources.existsByUrlIgnoreCase(url)) {
            return 0;
        }
        Set<Skill> skills = skillNames.stream()
            .map(framework::requireSkillByName)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        resources.save(new LearningResource(
            title,
            url,
            provider,
            description,
            type,
            difficulty,
            language,
            accessType,
            estimatedHours,
            skills
        ));
        return 1;
    }
}
