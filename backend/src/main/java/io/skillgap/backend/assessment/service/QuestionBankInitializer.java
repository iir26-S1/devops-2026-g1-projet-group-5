package io.skillgap.backend.assessment.service;

import io.skillgap.backend.assessment.domain.Question;
import io.skillgap.backend.assessment.repository.QuestionRepository;
import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.domain.JobSkillRequirement;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.repository.JobRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile({"local", "dev"})
@Order(2)
@RequiredArgsConstructor
@Slf4j
public class QuestionBankInitializer implements CommandLineRunner {

    private static final int QUESTIONS_PER_COMPETENCY = 2;
    private static final Map<String, List<DemoQuestion>> DEMO_QUESTIONS = Map.ofEntries(
        Map.entry("Docker", List.of(
            question("Demo: Which command lists currently running containers?", 1,
                List.of("docker ps", "docker images", "docker build", "docker volume ls"), 0,
                "docker ps lists running containers; docker images lists locally available images."),
            question("Demo: How can a Docker image be reduced while keeping build tools out of the runtime image?", 3,
                List.of("Use a multi-stage build and copy only runtime artifacts",
                    "Install build tools in every runtime layer", "Disable image layer caching",
                    "Run docker system prune during container startup"), 0,
                "A multi-stage build separates compilation from the final image and copies only required artifacts.")
        )),
        Map.entry("Kubernetes", List.of(
            question("Demo: Which Kubernetes resource declares a desired replica count for a stateless workload?", 2,
                List.of("Deployment", "ConfigMap", "Ingress", "PersistentVolume"), 0,
                "A Deployment manages ReplicaSets to keep the configured number of Pods running."),
            question("Demo: Which resource provides a stable network endpoint for a group of Pods?", 2,
                List.of("Service", "Secret", "Namespace", "CronJob"), 0,
                "A Service provides a stable address and routes traffic to matching Pods.")
        )),
        Map.entry("CI/CD Pipelines", List.of(
            question("Demo: What should a delivery pipeline do when an automated test stage fails?", 2,
                List.of("Stop promotion to deployment", "Deploy anyway and report later",
                    "Skip the failed stage on the next run", "Delete the test report"), 0,
                "A failed quality gate should block promotion so known-bad changes are not deployed."),
            question("Demo: Where should a pipeline store a deployment credential?", 2,
                List.of("A protected secret store or masked CI variable",
                    "A committed plaintext YAML file", "A public build log", "A container image label"), 0,
                "Protected secret storage keeps credentials out of source control and build output.")
        )),
        Map.entry("Linux Administration", List.of(
            question("Demo: Which command shows recent systemd journal entries for the nginx service?", 2,
                List.of("journalctl -u nginx", "chmod -u nginx", "mount -u nginx", "grep -u nginx /etc/fstab"), 0,
                "journalctl -u filters the system journal to the specified systemd unit."),
            question("Demo: Which permission mode gives the owner read/write access, the group read access, and others no access?", 2,
                List.of("640", "777", "600", "755"), 0,
                "Mode 640 is read/write for the owner, read-only for the group, and no permissions for others.")
        )),
        Map.entry("Terraform", List.of(
            question("Demo: Which Terraform command previews proposed infrastructure changes without applying them?", 2,
                List.of("terraform plan", "terraform destroy", "terraform init -upgrade", "terraform fmt -check"), 0,
                "terraform plan compares configuration with state and previews proposed changes."),
            question("Demo: What is a key benefit of storing Terraform state in a shared remote backend?", 3,
                List.of("Teams can share state and use backend-supported locking",
                    "Providers no longer need configuration", "Plans become unnecessary",
                    "Resources are automatically deleted after each run"), 0,
                "A remote backend centralizes state and can coordinate concurrent operations with locking.")
        )),
        Map.entry("Cloud Infrastructure", List.of(
            question("Demo: How can a service remain available if one cloud availability zone fails?", 2,
                List.of("Deploy redundant instances across multiple zones",
                    "Place every instance in one zone", "Disable health checks",
                    "Store the only backup on the affected instance"), 0,
                "Multi-zone redundancy reduces dependence on a single zone."),
            question("Demo: What is a sensible first step when cloud compute is consistently underutilized?", 2,
                List.of("Right-size the instances using measured utilization",
                    "Increase all instance sizes", "Disable monitoring", "Create duplicate idle instances"), 0,
                "Measured right-sizing can reduce spend while preserving the required capacity.")
        )),
        Map.entry("Networking & Security", List.of(
            question("Demo: How should an inbound firewall rule for an application be configured?", 2,
                List.of("Allow only required ports and trusted sources",
                    "Allow every port from every address", "Disable the firewall",
                    "Expose database ports publicly by default"), 0,
                "Restricting ports and sources follows least privilege and limits the attack surface."),
            question("Demo: What does TLS provide for a client connecting to a service?", 2,
                List.of("Encrypted transport and server identity verification",
                    "Automatic database backups", "Application-level authorization",
                    "Guaranteed protection from all malicious code"), 0,
                "TLS encrypts traffic in transit and can authenticate the server through certificates.")
        )),
        Map.entry("Microservices Architecture", List.of(
            question("Demo: How should a service protect itself from a slow downstream dependency?", 3,
                List.of("Use timeouts and bounded retries, with circuit breaking where appropriate",
                    "Retry every request forever", "Remove all request timeouts",
                    "Increase the caller's thread count without limits"), 0,
                "Bounded timeouts and retries prevent a failing dependency from exhausting caller resources."),
            question("Demo: Which practice best preserves service autonomy in a microservice system?", 3,
                List.of("Each service owns its data and exposes behavior through an API",
                    "All services write directly to one another's tables",
                    "Every service shares the same deployment lifecycle",
                    "Clients coordinate private database schemas"), 0,
                "Service-owned data reduces coupling and lets each service evolve its implementation.")
        )),
        Map.entry("Cost Optimization", List.of(
            question("Demo: What evidence should guide a decision to resize a cloud workload?", 2,
                List.of("Observed utilization and performance over representative periods",
                    "The instance name alone", "A single measurement during startup",
                    "The number of dashboards"), 0,
                "Representative utilization and performance data help avoid over- or under-provisioning."),
            question("Demo: Which combination helps teams identify unexpected cloud spending?", 2,
                List.of("Resource ownership tags, budgets, and spending alerts",
                    "Removing all resource tags", "Disabling billing exports",
                    "Waiting until the end of the year"), 0,
                "Tags support attribution, while budgets and alerts surface spend changes promptly.")
        )),
        Map.entry("Java / Spring Boot", List.of(
            question("Demo: Which dependency injection style makes a Spring service's required dependencies explicit?", 2,
                List.of("Constructor injection", "Looking up beans from a static global registry",
                    "Creating dependencies inside each method", "Reading dependencies from system output"), 0,
                "Constructor injection makes required dependencies explicit and supports immutable fields."),
            question("Demo: Where should a Spring transaction boundary for a multi-step business operation normally live?", 3,
                List.of("At the service method coordinating the operation",
                    "In a response DTO", "In a log message", "Only in the browser"), 0,
                "The service layer coordinates business work and is the appropriate transaction boundary.")
        )),
        Map.entry("Angular / TypeScript", List.of(
            question("Demo: What is a benefit of using typed Angular form controls?", 2,
                List.of("Form values and operations are checked against declared types",
                    "Runtime validation becomes unnecessary", "All server errors disappear",
                    "The form bypasses accessibility requirements"), 0,
                "Typed controls let TypeScript check form values and reduce accidental type mismatches."),
            question("Demo: How should an Angular component clean up a subscription tied to its lifetime?", 2,
                List.of("Use takeUntilDestroyed with the component's injection context",
                    "Keep every subscription forever", "Disable change detection",
                    "Store subscriptions in an untyped global variable"), 0,
                "takeUntilDestroyed completes the subscription when its owning Angular context is destroyed.")
        )),
        Map.entry("Relational Databases / SQL", List.of(
            question("Demo: What is a useful first step when a frequently executed query filters on a column?", 2,
                List.of("Inspect the query plan and consider an appropriate index",
                    "Add an index to every column without measurement",
                    "Remove the filter", "Disable transaction isolation"), 0,
                "The query plan reveals access patterns and helps determine whether an index is appropriate."),
            question("Demo: What does a foreign key constraint help ensure?", 2,
                List.of("Referenced rows exist, preserving referential integrity",
                    "Every query uses an index", "All columns are unique",
                    "Transactions never fail"), 0,
                "A foreign key prevents references to rows that do not exist in the related table.")
        )),
        Map.entry("REST API Design", List.of(
            question("Demo: Which HTTP status is appropriate when a POST request creates a resource successfully?", 1,
                List.of("201 Created", "204 No Content", "400 Bad Request", "404 Not Found"), 0,
                "201 Created communicates that the request created a resource."),
            question("Demo: How should an API respond when a request body fails validation?", 2,
                List.of("Return HTTP 400 with a clear validation error",
                    "Return HTTP 200 with a fabricated resource", "Return HTTP 500",
                    "Silently ignore invalid fields"), 0,
                "Invalid client input should receive a client-error response with actionable validation details.")
        )),
        Map.entry("Git & Testing", List.of(
            question("Demo: What makes a unit test useful for a business rule?", 1,
                List.of("It isolates the rule and asserts a deterministic outcome",
                    "It asserts only that the test framework started",
                    "It depends on a production database", "It catches and ignores every exception"), 0,
                "A focused deterministic test directly verifies the rule without unrelated infrastructure."),
            question("Demo: How should a developer undo a commit that has already been shared with teammates?", 2,
                List.of("Create a revert commit", "Rewrite shared history with reset and force-push",
                    "Delete the repository", "Remove the commit from a local editor only"), 0,
                "A revert records an inverse change without rewriting history shared by other contributors.")
        ))
    );

    private final JobRepository jobs;
    private final QuestionRepository questions;

    @Override
    @Transactional
    public void run(String... args) {
        Map<Long, Skill> competencies = activeCompetencies();
        int created = competencies.values().stream()
            .mapToInt(this::seed)
            .sum();
        log.info(
            "Local assessment question bank initialized: {} active competencies, {} questions created",
            competencies.size(),
            created
        );
    }

    private Map<Long, Skill> activeCompetencies() {
        Map<Long, Skill> competencies = new LinkedHashMap<>();
        for (Job job : jobs.findActiveWithSkills()) {
            for (JobSkillRequirement requirement : job.getSkills()) {
                Skill skill = requirement.getSkill();
                if (skill.isActive()) {
                    competencies.putIfAbsent(skill.getId(), skill);
                }
            }
        }
        return competencies;
    }

    private int seed(Skill skill) {
        long available = questions.countBySkillId(skill.getId());
        if (available >= QUESTIONS_PER_COMPETENCY) {
            return 0;
        }

        List<DemoQuestion> demoQuestions = DEMO_QUESTIONS.get(skill.getName());
        if (demoQuestions == null) {
            throw new IllegalStateException(
                "No local assessment questions are defined for active competency: " + skill.getName()
            );
        }

        int created = 0;
        for (DemoQuestion demoQuestion : demoQuestions) {
            if (available >= QUESTIONS_PER_COMPETENCY) {
                break;
            }
            if (!questions.existsBySkillIdAndPrompt(skill.getId(), demoQuestion.prompt())) {
                questions.save(new Question(
                    skill,
                    demoQuestion.prompt(),
                    demoQuestion.difficulty(),
                    demoQuestion.options(),
                    List.of(demoQuestion.correctOptionIndex()),
                    demoQuestion.explanation()
                ));
                available++;
                created++;
            }
        }

        if (available < QUESTIONS_PER_COMPETENCY) {
            throw new IllegalStateException(
                "Could not seed enough local assessment questions for active competency: " + skill.getName()
            );
        }
        return created;
    }

    private static DemoQuestion question(
        String prompt,
        int difficulty,
        List<String> options,
        int correctOptionIndex,
        String explanation
    ) {
        return new DemoQuestion(prompt, difficulty, options, correctOptionIndex, explanation);
    }

    private record DemoQuestion(
        String prompt,
        int difficulty,
        List<String> options,
        int correctOptionIndex,
        String explanation
    ) {
    }
}
