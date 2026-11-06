package io.skillgap.backend.framework.web;

import io.skillgap.backend.framework.service.FrameworkService;
import io.skillgap.backend.framework.web.dto.ActiveStatusRequest;
import io.skillgap.backend.framework.web.dto.JobDetailResponse;
import io.skillgap.backend.framework.web.dto.JobRequest;
import io.skillgap.backend.framework.web.dto.JobResponse;
import io.skillgap.backend.framework.web.dto.JobSkillLevelRequest;
import io.skillgap.backend.framework.web.dto.JobSkillRequest;
import io.skillgap.backend.framework.web.dto.SkillExpectation;
import io.skillgap.backend.framework.web.dto.SkillRequest;
import io.skillgap.backend.framework.web.dto.SkillResponse;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Slf4j
public class FrameworkController {

    private final FrameworkService service;

    @GetMapping("/jobs")
    public List<JobResponse> jobs() {
        return service.publicJobs();
    }

    @GetMapping("/jobs/{id}")
    public JobDetailResponse job(@PathVariable Long id) {
        return service.job(id);
    }

    @PostMapping("/jobs")
    @ResponseStatus(HttpStatus.CREATED)
    public JobResponse createJob(@Valid @RequestBody JobRequest request) {
        return service.createJob(request);
    }

    @PutMapping("/jobs/{id}")
    public JobResponse updateJob(@PathVariable Long id, @Valid @RequestBody JobRequest request) {
        return service.updateJob(id, request);
    }

    @PatchMapping("/jobs/{id}")
    public JobResponse statusJob(@PathVariable Long id, @Valid @RequestBody ActiveStatusRequest request) {
        return service.statusJob(id, request.active());
    }

    @GetMapping("/admin/jobs")
    public List<JobDetailResponse> adminJobs() {
        return service.adminJobs();
    }

    @GetMapping("/skills")
    public List<SkillResponse> skills() {
        return service.skills(false);
    }

    @GetMapping("/admin/skills")
    public List<SkillResponse> adminSkills() {
        return service.skills(true);
    }

    @PostMapping("/skills")
    @ResponseStatus(HttpStatus.CREATED)
    public SkillResponse createSkill(@Valid @RequestBody SkillRequest request) {
        return service.createSkill(request);
    }

    @PutMapping("/skills/{id}")
    public SkillResponse updateSkill(@PathVariable Long id, @Valid @RequestBody SkillRequest request) {
        return service.updateSkill(id, request);
    }

    @PatchMapping("/skills/{id}")
    public SkillResponse statusSkill(@PathVariable Long id, @Valid @RequestBody ActiveStatusRequest request) {
        return service.statusSkill(id, request.active());
    }

    @PostMapping("/jobs/{id}/skills")
    @ResponseStatus(HttpStatus.CREATED)
    public SkillExpectation assign(@PathVariable Long id, @Valid @RequestBody JobSkillRequest request) {
        return service.assign(id, request);
    }

    @PutMapping("/jobs/{id}/skills/{skillId}")
    public SkillExpectation level(
        @PathVariable Long id,
        @PathVariable Long skillId,
        @Valid @RequestBody JobSkillLevelRequest request
    ) {
        return service.level(id, skillId, request.targetLevel());
    }

    @DeleteMapping("/jobs/{id}/skills/{skillId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id, @PathVariable Long skillId) {
        service.remove(id, skillId);
    }
}
