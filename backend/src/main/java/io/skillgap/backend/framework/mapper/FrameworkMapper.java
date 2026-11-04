package io.skillgap.backend.framework.mapper;

import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.domain.JobSkillRequirement;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.web.dto.JobResponse;
import io.skillgap.backend.framework.web.dto.SkillExpectation;
import io.skillgap.backend.framework.web.dto.SkillResponse;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface FrameworkMapper {

    JobResponse toJobResponse(Job job);

    List<JobResponse> toJobResponses(List<Job> jobs);

    SkillResponse toSkillResponse(Skill skill);

    List<SkillResponse> toSkillResponses(List<Skill> skills);

    @Mapping(source = "skill.id", target = "skillId")
    @Mapping(source = "skill.name", target = "name")
    @Mapping(source = "targetLevel", target = "targetLevel")
    SkillExpectation toSkillExpectation(JobSkillRequirement requirement);
}
