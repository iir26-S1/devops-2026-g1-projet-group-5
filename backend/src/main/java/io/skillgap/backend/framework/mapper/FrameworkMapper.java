package io.skillgap.backend.framework.mapper;

import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.domain.JobSkillRequirement;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.web.dto.JobDetailResponse;
import io.skillgap.backend.framework.web.dto.JobResponse;
import io.skillgap.backend.framework.web.dto.SkillExpectation;
import io.skillgap.backend.framework.web.dto.SkillResponse;
import java.util.List;
import org.mapstruct.IterableMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface FrameworkMapper {

    @Named("summaryJob")
    JobResponse toJobResponse(Job job);

    @IterableMapping(qualifiedByName = "summaryJob")
    List<JobResponse> toJobResponses(List<Job> jobs);

    @Named("fullJobDetail")
    JobDetailResponse toJobDetailResponse(Job job);

    @IterableMapping(qualifiedByName = "fullJobDetail")
    List<JobDetailResponse> toJobDetailResponses(List<Job> jobs);

    @Named("publicJobDetail")
    @Mapping(target = "skills", expression = "java(mapActiveSkills(job))")
    JobDetailResponse toPublicJobDetailResponse(Job job);

    @IterableMapping(qualifiedByName = "publicJobDetail")
    List<JobDetailResponse> toPublicJobDetailResponses(List<Job> jobs);

    SkillResponse toSkillResponse(Skill skill);

    List<SkillResponse> toSkillResponses(List<Skill> skills);

    @Mapping(source = "skill.id", target = "skillId")
    @Mapping(source = "skill.name", target = "name")
    @Mapping(source = "targetLevel", target = "targetLevel")
    SkillExpectation toSkillExpectation(JobSkillRequirement requirement);

    default List<SkillExpectation> mapActiveSkills(Job job) {
        if (job.getSkills() == null) {
            return List.of();
        }
        return job.getSkills().stream()
                .filter(req -> req.getSkill() != null && req.getSkill().isActive())
                .map(this::toSkillExpectation)
                .toList();
    }
}
