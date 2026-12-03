package io.skillgap.backend.framework;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.skillgap.backend.common.error.DuplicateResourceException;
import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.domain.JobSkillRequirement;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.mapper.FrameworkMapper;
import io.skillgap.backend.framework.repository.JobRepository;
import io.skillgap.backend.framework.repository.RequirementRepository;
import io.skillgap.backend.framework.repository.SkillRepository;
import io.skillgap.backend.framework.service.FrameworkService;
import io.skillgap.backend.framework.web.dto.AssignRequest;
import io.skillgap.backend.framework.web.dto.JobDetailResponse;
import io.skillgap.backend.framework.web.dto.JobRequest;
import io.skillgap.backend.framework.web.dto.JobResponse;
import io.skillgap.backend.framework.web.dto.JobSkillRequest;
import io.skillgap.backend.framework.web.dto.SkillExpectation;
import io.skillgap.backend.framework.web.dto.SkillRequest;
import io.skillgap.backend.framework.web.dto.SkillResponse;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class FrameworkServiceTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private RequirementRepository requirementRepository;

    private FrameworkService service;

    @BeforeEach
    void setUp() {
        FrameworkMapper mapper = Mappers.getMapper(FrameworkMapper.class);
        service = new FrameworkService(jobRepository, skillRepository, requirementRepository, mapper);
    }

    @Test
    void jobs_returnsActiveJobsWhenAllIsFalse() {
        Job job = new Job("DevOps Engineer", "Delivery automation", "Platform");
        when(jobRepository.findActiveWithSkills()).thenReturn(List.of(job));

        List<JobResponse> result = service.jobs(false);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).title()).isEqualTo("DevOps Engineer");
        verify(jobRepository).findActiveWithSkills();
    }

    @Test
    void jobs_returnsAllJobsWhenAllIsTrue() {
        Job activeJob = new Job("DevOps Engineer", "Delivery automation", "Platform");
        Job archivedJob = new Job("Legacy Role", "Deprecated", "Platform");
        archivedJob.setActive(false);

        when(jobRepository.findAllWithSkills()).thenReturn(List.of(activeJob, archivedJob));

        List<JobResponse> result = service.jobs(true);

        assertThat(result).hasSize(2);
        verify(jobRepository).findAllWithSkills();
    }

    @Test
    void job_returnsJobWhenFound() {
        Job job = new Job("Cloud Architect", "Cloud systems", "Infrastructure");
        when(jobRepository.findActiveByIdWithSkills(1L)).thenReturn(Optional.of(job));

        JobDetailResponse response = service.job(1L);

        assertThat(response.title()).isEqualTo("Cloud Architect");
        assertThat(response.category()).isEqualTo("Infrastructure");
    }

    @Test
    void job_throwsEntityNotFoundExceptionWhenMissing() {
        when(jobRepository.findActiveByIdWithSkills(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.job(999L))
            .isInstanceOf(EntityNotFoundException.class)
            .hasMessage("Profession not found");
    }

    @Test
    void findActiveJob_returnsEmptyWhenJobIsMissingOrInactive() {
        when(jobRepository.findActiveByIdWithSkills(999L)).thenReturn(Optional.empty());

        Optional<JobDetailResponse> result = service.findActiveJob(999L);

        assertThat(result).isEmpty();
    }

    @Test
    void job_throwsEntityNotFoundExceptionWhenInactive() {
        when(jobRepository.findActiveByIdWithSkills(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.job(2L))
            .isInstanceOf(EntityNotFoundException.class)
            .hasMessage("Profession not found");
    }

    @Test
    void requireActiveJobForSelection_returnsJobWhenActive() {
        Job job = new Job("DevOps Engineer", "Delivery automation", "Platform");
        when(jobRepository.findById(1L)).thenReturn(Optional.of(job));

        Job result = service.requireActiveJobForSelection(1L);

        assertThat(result.getTitle()).isEqualTo("DevOps Engineer");
    }

    @Test
    void requireActiveJobForSelection_throwsConflictWhenInactive() {
        Job job = new Job("DevOps Engineer", "Delivery automation", "Platform");
        job.setActive(false);
        when(jobRepository.findById(1L)).thenReturn(Optional.of(job));

        assertThatThrownBy(() -> service.requireActiveJobForSelection(1L))
            .isInstanceOf(io.skillgap.backend.common.error.InactiveResourceException.class)
            .hasMessage("Profession is inactive and cannot be selected as a target");
    }

    @Test
    void requireActiveJobForSelection_throwsNotFoundWhenMissing() {
        when(jobRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.requireActiveJobForSelection(999L))
            .isInstanceOf(EntityNotFoundException.class)
            .hasMessage("Profession not found");
    }

    @Test
    void createJob_savesAndReturnsJobWhenTitleIsUnique() {
        JobRequest request = new JobRequest("Site Reliability Engineer", "Reliability", "Platform");
        when(jobRepository.existsByTitleIgnoreCase("Site Reliability Engineer")).thenReturn(false);
        when(jobRepository.save(any(Job.class))).thenAnswer(invocation -> invocation.getArgument(0));

        JobResponse response = service.createJob(request);

        assertThat(response.title()).isEqualTo("Site Reliability Engineer");
        verify(jobRepository).save(any(Job.class));
    }

    @Test
    void createJob_throwsDataIntegrityViolationExceptionWhenTitleExists() {
        JobRequest request = new JobRequest("DevOps Engineer", "Description", "Platform");
        when(jobRepository.existsByTitleIgnoreCase("DevOps Engineer")).thenReturn(true);

        assertThatThrownBy(() -> service.createJob(request))
            .isInstanceOf(DuplicateResourceException.class)
            .hasMessage("Profession title already exists");
    }

    @Test
    void updateJob_modifiesFieldsWhenJobExists() {
        Job existing = new Job("Old Title", "Old Desc", "Old Cat");
        when(jobRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(jobRepository.existsByTitleIgnoreCaseAndIdNot("New Title", 1L)).thenReturn(false);

        JobRequest update = new JobRequest("New Title", "New Desc", "New Cat");
        JobResponse response = service.updateJob(1L, update);

        assertThat(response.title()).isEqualTo("New Title");
        assertThat(response.description()).isEqualTo("New Desc");
        assertThat(response.category()).isEqualTo("New Cat");
    }

    @Test
    void updateJob_throwsConflictWhenTitleAlreadyTakenByAnotherJob() {
        Job existing = new Job("Old Title", "Old Desc", "Old Cat");
        when(jobRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(jobRepository.existsByTitleIgnoreCaseAndIdNot("Existing Other Title", 1L)).thenReturn(true);

        JobRequest update = new JobRequest("Existing Other Title", "New Desc", "New Cat");

        assertThatThrownBy(() -> service.updateJob(1L, update))
            .isInstanceOf(DuplicateResourceException.class)
            .hasMessage("Profession title already exists");
    }

    @Test
    void statusJob_togglesActiveState() {
        Job job = new Job("Role", "Desc", "Cat");
        when(jobRepository.findById(1L)).thenReturn(Optional.of(job));

        JobResponse response = service.statusJob(1L, false);

        assertThat(response.active()).isFalse();
        assertThat(job.isActive()).isFalse();
    }

    @Test
    void createSkill_savesSkillWhenNameIsUnique() {
        SkillRequest request = new SkillRequest("Terraform", "Infrastructure", "IaC tool");
        when(skillRepository.existsByNameIgnoreCase("Terraform")).thenReturn(false);
        when(skillRepository.save(any(Skill.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SkillResponse response = service.createSkill(request);

        assertThat(response.name()).isEqualTo("Terraform");
        assertThat(response.category()).isEqualTo("Infrastructure");
    }

    @Test
    void createSkill_throwsExceptionWhenNameAlreadyExists() {
        SkillRequest request = new SkillRequest("Docker", "Containers", "Engine");
        when(skillRepository.existsByNameIgnoreCase("Docker")).thenReturn(true);

        assertThatThrownBy(() -> service.createSkill(request))
            .isInstanceOf(DuplicateResourceException.class)
            .hasMessage("Skill name already exists");
    }

    @Test
    void updateSkill_updatesExistingSkill() {
        Skill skill = new Skill("Old Skill", "Old Cat", "Old Desc");
        when(skillRepository.findById(2L)).thenReturn(Optional.of(skill));
        when(skillRepository.existsByNameIgnoreCaseAndIdNot("New Skill", 2L)).thenReturn(false);

        SkillRequest update = new SkillRequest("New Skill", "New Cat", "New Desc");
        SkillResponse response = service.updateSkill(2L, update);

        assertThat(response.name()).isEqualTo("New Skill");
        assertThat(response.category()).isEqualTo("New Cat");
    }

    @Test
    void updateSkill_throwsConflictWhenNameAlreadyTakenByAnotherSkill() {
        Skill skill = new Skill("Old Skill", "Old Cat", "Old Desc");
        when(skillRepository.findById(2L)).thenReturn(Optional.of(skill));
        when(skillRepository.existsByNameIgnoreCaseAndIdNot("Duplicate Skill", 2L)).thenReturn(true);

        SkillRequest update = new SkillRequest("Duplicate Skill", "New Cat", "New Desc");

        assertThatThrownBy(() -> service.updateSkill(2L, update))
            .isInstanceOf(DuplicateResourceException.class)
            .hasMessage("Skill name already exists");
    }

    @Test
    void statusSkill_togglesActiveState() {
        Skill skill = new Skill("Kubernetes", "Platform", "K8s");
        when(skillRepository.findById(5L)).thenReturn(Optional.of(skill));

        SkillResponse response = service.statusSkill(5L, false);

        assertThat(response.active()).isFalse();
        assertThat(skill.isActive()).isFalse();
    }

    @Test
    void assign_addsSkillRequirementWhenValid() {
        Job job = new Job("DevOps Engineer", "Desc", "Platform");
        Skill skill = new Skill("Kubernetes", "Platform", "K8s");
        AssignRequest request = new AssignRequest(20L, 4);

        when(jobRepository.findById(1L)).thenReturn(Optional.of(job));
        when(skillRepository.findById(20L)).thenReturn(Optional.of(skill));
        when(requirementRepository.existsByJobIdAndSkillId(1L, skill.getId())).thenReturn(false);
        when(requirementRepository.save(any(JobSkillRequirement.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        SkillExpectation expectation = service.assign(1L, request);

        assertThat(expectation.name()).isEqualTo("Kubernetes");
        assertThat(expectation.targetLevel()).isEqualTo(4);
    }

    @Test
    void assign_throwsExceptionWhenSkillAlreadyAssigned() {
        Job job = new Job("DevOps Engineer", "Desc", "Platform");
        Skill skill = new Skill("Docker", "Platform", "Containers");
        AssignRequest request = new AssignRequest(10L, 3);

        when(jobRepository.findById(1L)).thenReturn(Optional.of(job));
        when(skillRepository.findById(10L)).thenReturn(Optional.of(skill));
        when(requirementRepository.existsByJobIdAndSkillId(1L, skill.getId())).thenReturn(true);

        assertThatThrownBy(() -> service.assign(1L, request))
            .isInstanceOf(DuplicateResourceException.class)
            .hasMessage("Skill is already assigned to this profession");
    }

    @Test
    void assign_throwsBadRequestWhenSkillIsArchived() {
        Job job = new Job("DevOps Engineer", "Desc", "Platform");
        Skill archivedSkill = new Skill("Legacy Tech", "Platform", "Archived");
        archivedSkill.setActive(false);
        JobSkillRequest request = new JobSkillRequest(99L, 3);

        when(jobRepository.findById(1L)).thenReturn(Optional.of(job));
        when(skillRepository.findById(99L)).thenReturn(Optional.of(archivedSkill));

        assertThatThrownBy(() -> service.assign(1L, request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Cannot assign an archived skill to a profession");
    }

    @Test
    void jobs_filtersArchivedLinkedSkillsInPublicMode() {
        Job job = new Job("DevOps Engineer", "Desc", "Platform");
        Skill activeSkill = new Skill("Docker", "Platform", "Containers");
        Skill archivedSkill = new Skill("Old Tech", "Platform", "Deprecated");
        archivedSkill.setActive(false);

        JobSkillRequirement activeLink = new JobSkillRequirement(job, activeSkill, 4);
        JobSkillRequirement archivedLink = new JobSkillRequirement(job, archivedSkill, 2);
        job.getSkills().add(activeLink);
        job.getSkills().add(archivedLink);

        when(jobRepository.findActiveByIdWithSkills(1L)).thenReturn(Optional.of(job));
        when(jobRepository.findAllWithSkills()).thenReturn(List.of(job));

        JobDetailResponse publicJob = service.job(1L);
        assertThat(publicJob.skills()).hasSize(1);
        assertThat(publicJob.skills().get(0).name()).isEqualTo("Docker");

        List<JobDetailResponse> adminJobs = service.adminJobs();
        assertThat(adminJobs).hasSize(1);
        assertThat(adminJobs.get(0).skills()).hasSize(2);
    }

    @Test
    void assign_rejectsInvalidTargetLevelsInEntityConstructor() {
        Job job = new Job("DevOps Engineer", "Desc", "Platform");
        Skill skill = new Skill("Docker", "Platform", "Containers");

        assertThatThrownBy(() -> new JobSkillRequirement(job, skill, 0))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("targetLevel must be between 1 and 5");

        assertThatThrownBy(() -> new JobSkillRequirement(job, skill, 6))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("targetLevel must be between 1 and 5");
    }

    @Test
    void level_updatesTargetLevelOnExistingAssignment() {
        Job job = new Job("DevOps Engineer", "Desc", "Platform");
        Skill skill = new Skill("Docker", "Platform", "Containers");
        JobSkillRequirement requirement = new JobSkillRequirement(job, skill, 3);

        when(jobRepository.findById(1L)).thenReturn(Optional.of(job));
        when(requirementRepository.findByJobIdAndSkillId(1L, 10L)).thenReturn(Optional.of(requirement));

        SkillExpectation expectation = service.level(1L, 10L, 5);

        assertThat(expectation.targetLevel()).isEqualTo(5);
        assertThat(requirement.getTargetLevel()).isEqualTo(5);
    }

    @Test
    void level_throwsEntityNotFoundExceptionWhenAssignmentMissing() {
        Job job = new Job("DevOps Engineer", "Desc", "Platform");
        when(jobRepository.findById(1L)).thenReturn(Optional.of(job));
        when(requirementRepository.findByJobIdAndSkillId(1L, 99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.level(1L, 99L, 4))
            .isInstanceOf(EntityNotFoundException.class)
            .hasMessage("Skill assignment not found");
    }

    @Test
    void remove_deletesAssignmentWhenExists() {
        Job job = new Job("DevOps Engineer", "Desc", "Platform");
        when(jobRepository.findById(1L)).thenReturn(Optional.of(job));
        when(requirementRepository.existsByJobIdAndSkillId(1L, 10L)).thenReturn(true);

        service.remove(1L, 10L);

        verify(requirementRepository).deleteByJobIdAndSkillId(1L, 10L);
    }

    @Test
    void remove_throwsEntityNotFoundExceptionWhenAssignmentDoesNotExist() {
        Job job = new Job("DevOps Engineer", "Desc", "Platform");
        when(jobRepository.findById(1L)).thenReturn(Optional.of(job));
        when(requirementRepository.existsByJobIdAndSkillId(1L, 99L)).thenReturn(false);

        assertThatThrownBy(() -> service.remove(1L, 99L))
            .isInstanceOf(EntityNotFoundException.class)
            .hasMessage("Skill assignment not found");
    }
}
