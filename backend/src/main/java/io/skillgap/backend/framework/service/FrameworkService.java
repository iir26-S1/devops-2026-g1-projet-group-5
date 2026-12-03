package io.skillgap.backend.framework.service;

import io.skillgap.backend.common.error.DuplicateResourceException;
import io.skillgap.backend.common.error.InactiveResourceException;
import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.domain.JobSkillRequirement;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.mapper.FrameworkMapper;
import io.skillgap.backend.framework.repository.JobRepository;
import io.skillgap.backend.framework.repository.RequirementRepository;
import io.skillgap.backend.framework.repository.SkillRepository;
import io.skillgap.backend.framework.web.dto.AssignRequest;
import io.skillgap.backend.framework.web.dto.JobDetailResponse;
import io.skillgap.backend.framework.web.dto.JobRequest;
import io.skillgap.backend.framework.web.dto.JobResponse;
import io.skillgap.backend.framework.web.dto.JobSkillRequest;
import io.skillgap.backend.framework.web.dto.SkillExpectation;
import io.skillgap.backend.framework.web.dto.SkillRequest;
import io.skillgap.backend.framework.web.dto.SkillResponse;
import jakarta.persistence.EntityNotFoundException;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class FrameworkService {

    private final JobRepository jobs;
    private final SkillRepository skills;
    private final RequirementRepository links;
    private final FrameworkMapper mapper;

    @Transactional(readOnly = true)
    public List<JobResponse> publicJobs() {
        return mapper.toJobResponses(jobs.findActiveWithSkills());
    }

    @Transactional(readOnly = true)
    public List<JobDetailResponse> adminJobs() {
        return mapper.toJobDetailResponses(jobs.findAllWithSkills());
    }

    @Transactional(readOnly = true)
    public List<JobResponse> jobs(boolean all) {
        List<Job> source = all ? jobs.findAllWithSkills() : jobs.findActiveWithSkills();
        return mapper.toJobResponses(source);
    }

    @Transactional(readOnly = true)
    public JobDetailResponse job(Long id) {
        return findActiveJob(id)
            .orElseThrow(() -> new EntityNotFoundException("Profession not found"));
    }

    @Transactional(readOnly = true)
    public Optional<JobDetailResponse> findActiveJob(Long id) {
        return jobs.findActiveByIdWithSkills(id)
            .map(mapper::toPublicJobDetailResponse);
    }

    @Transactional(readOnly = true)
    public Job requireActiveJobForSelection(Long id) {
        Job job = requireJob(id);
        if (!job.isActive()) {
            throw new InactiveResourceException("Profession is inactive and cannot be selected as a target");
        }
        return job;
    }

    @Transactional(readOnly = true)
    public Job requireActiveJobWithSkills(Long id) {
        return jobs.findActiveByIdWithSkills(id)
            .orElseThrow(() -> new EntityNotFoundException("Profession not found"));
    }

    public JobResponse createJob(JobRequest request) {
        if (jobs.existsByTitleIgnoreCase(request.title().trim())) {
            throw new DuplicateResourceException("Profession title already exists");
        }
        Job job = new Job(request.title().trim(), request.description(), request.category().trim());
        return mapper.toJobResponse(jobs.save(job));
    }

    public JobResponse updateJob(Long id, JobRequest request) {
        Job job = requireJob(id);
        if (jobs.existsByTitleIgnoreCaseAndIdNot(request.title().trim(), id)) {
            throw new DuplicateResourceException("Profession title already exists");
        }
        job.update(request.title().trim(), request.description(), request.category().trim());
        return mapper.toJobResponse(job);
    }

    public JobResponse statusJob(Long id, boolean active) {
        Job job = requireJob(id);
        job.setActive(active);
        return mapper.toJobResponse(job);
    }

    @Transactional(readOnly = true)
    public List<SkillResponse> skills(boolean all) {
        List<Skill> source = all ? skills.findAll() : skills.findByActiveTrueOrderByNameAsc();
        return mapper.toSkillResponses(source);
    }

    public SkillResponse createSkill(SkillRequest request) {
        if (skills.existsByNameIgnoreCase(request.name().trim())) {
            throw new DuplicateResourceException("Skill name already exists");
        }
        Skill skill = new Skill(request.name().trim(), request.category().trim(), request.description());
        return mapper.toSkillResponse(skills.save(skill));
    }

    public SkillResponse updateSkill(Long id, SkillRequest request) {
        Skill skill = requireSkill(id);
        if (skills.existsByNameIgnoreCaseAndIdNot(request.name().trim(), id)) {
            throw new DuplicateResourceException("Skill name already exists");
        }
        skill.update(request.name().trim(), request.category().trim(), request.description());
        return mapper.toSkillResponse(skill);
    }

    public SkillResponse statusSkill(Long id, boolean active) {
        Skill skill = requireSkill(id);
        skill.setActive(active);
        return mapper.toSkillResponse(skill);
    }

    @Transactional(readOnly = true)
    public Skill requireSkillByName(String name) {
        return skills.findByNameIgnoreCase(name.trim())
            .orElseThrow(() -> new EntityNotFoundException("Skill not found: " + name));
    }

    @Transactional(readOnly = true)
    public Set<Skill> requireActiveSkills(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("At least one skill must be linked to the resource");
        }
        Set<Long> distinctIds = new LinkedHashSet<>(ids);
        List<Skill> found = skills.findAllById(distinctIds);
        if (found.size() != distinctIds.size()) {
            throw new EntityNotFoundException("One or more skills were not found");
        }
        Set<Skill> resolved = new LinkedHashSet<>(found);
        if (resolved.stream().anyMatch(skill -> !skill.isActive())) {
            throw new IllegalArgumentException("Cannot link an archived skill");
        }
        return resolved;
    }

    public SkillExpectation assign(Long jobId, JobSkillRequest request) {
        Job job = requireJob(jobId);
        Skill skill = requireSkill(request.skillId());
        if (!skill.isActive()) {
            throw new IllegalArgumentException("Cannot assign an archived skill to a profession");
        }
        if (links.existsByJobIdAndSkillId(jobId, skill.getId())) {
            throw new DuplicateResourceException("Skill is already assigned to this profession");
        }
        JobSkillRequirement requirement = links.save(new JobSkillRequirement(job, skill, request.targetLevel()));
        return mapper.toSkillExpectation(requirement);
    }

    public SkillExpectation assign(Long jobId, AssignRequest request) {
        return assign(jobId, new JobSkillRequest(request.skillId(), request.targetLevel()));
    }

    public SkillExpectation level(Long jobId, Long skillId, int targetLevel) {
        requireJob(jobId);
        JobSkillRequirement requirement = links.findByJobIdAndSkillId(jobId, skillId)
            .orElseThrow(() -> new EntityNotFoundException("Skill assignment not found"));
        requirement.setTargetLevel(targetLevel);
        return mapper.toSkillExpectation(requirement);
    }

    public void remove(Long jobId, Long skillId) {
        requireJob(jobId);
        if (!links.existsByJobIdAndSkillId(jobId, skillId)) {
            throw new EntityNotFoundException("Skill assignment not found");
        }
        links.deleteByJobIdAndSkillId(jobId, skillId);
    }

    private Job requireJob(Long id) {
        return jobs.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Profession not found"));
    }

    private Job requireJobWithSkills(Long id) {
        return jobs.findByIdWithSkills(id)
            .orElseThrow(() -> new EntityNotFoundException("Profession not found"));
    }

    private Skill requireSkill(Long id) {
        return skills.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Skill not found"));
    }
}
