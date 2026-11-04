package io.skillgap.backend.framework.service;

import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.domain.JobSkillRequirement;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.mapper.FrameworkMapper;
import io.skillgap.backend.framework.repository.JobRepository;
import io.skillgap.backend.framework.repository.RequirementRepository;
import io.skillgap.backend.framework.repository.SkillRepository;
import io.skillgap.backend.framework.web.dto.AssignRequest;
import io.skillgap.backend.framework.web.dto.JobRequest;
import io.skillgap.backend.framework.web.dto.JobResponse;
import io.skillgap.backend.framework.web.dto.SkillExpectation;
import io.skillgap.backend.framework.web.dto.SkillRequest;
import io.skillgap.backend.framework.web.dto.SkillResponse;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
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
    public List<JobResponse> jobs(boolean all) {
        List<Job> source = all ? jobs.findAllWithSkills() : jobs.findActiveWithSkills();
        return mapper.toJobResponses(source);
    }

    @Transactional(readOnly = true)
    public JobResponse job(Long id) {
        return mapper.toJobResponse(requireJobWithSkills(id));
    }

    public JobResponse createJob(JobRequest request) {
        if (jobs.existsByTitleIgnoreCase(request.title().trim())) {
            throw new DataIntegrityViolationException("Profession title already exists");
        }
        Job job = new Job(request.title().trim(), request.description(), request.category().trim());
        return mapper.toJobResponse(jobs.save(job));
    }

    public JobResponse updateJob(Long id, JobRequest request) {
        Job job = requireJob(id);
        if (jobs.existsByTitleIgnoreCaseAndIdNot(request.title().trim(), id)) {
            throw new DataIntegrityViolationException("Profession title already exists");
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
            throw new DataIntegrityViolationException("Skill name already exists");
        }
        Skill skill = new Skill(request.name().trim(), request.category().trim(), request.description());
        return mapper.toSkillResponse(skills.save(skill));
    }

    public SkillResponse updateSkill(Long id, SkillRequest request) {
        Skill skill = requireSkill(id);
        if (skills.existsByNameIgnoreCaseAndIdNot(request.name().trim(), id)) {
            throw new DataIntegrityViolationException("Skill name already exists");
        }
        skill.update(request.name().trim(), request.category().trim(), request.description());
        return mapper.toSkillResponse(skill);
    }

    public SkillResponse statusSkill(Long id, boolean active) {
        Skill skill = requireSkill(id);
        skill.setActive(active);
        return mapper.toSkillResponse(skill);
    }

    public SkillExpectation assign(Long jobId, AssignRequest request) {
        Job job = requireJob(jobId);
        Skill skill = requireSkill(request.skillId());
        if (links.existsByJobIdAndSkillId(jobId, skill.getId())) {
            throw new DataIntegrityViolationException("Skill is already assigned");
        }
        JobSkillRequirement requirement = links.save(new JobSkillRequirement(job, skill, request.targetLevel()));
        return mapper.toSkillExpectation(requirement);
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
