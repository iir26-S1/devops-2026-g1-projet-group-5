package io.skillgap.backend.catalog.mapper;

import io.skillgap.backend.catalog.domain.LearningResource;
import io.skillgap.backend.catalog.web.dto.ResourceResponse;
import io.skillgap.backend.catalog.web.dto.ResourceSkill;
import io.skillgap.backend.framework.domain.Skill;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.data.domain.Page;

@Mapper(componentModel = "spring")
public interface LearningResourceMapper {

    @Mapping(target = "skills", expression = "java(toResourceSkills(resource.getSkills()))")
    ResourceResponse toResourceResponse(LearningResource resource);

    List<ResourceResponse> toResourceResponses(List<LearningResource> resources);

    default Page<ResourceResponse> toResourcePage(Page<LearningResource> resources) {
        return resources.map(this::toResourceResponse);
    }

    default List<ResourceSkill> toResourceSkills(Set<Skill> skills) {
        if (skills == null) {
            return List.of();
        }
        return skills.stream()
            .sorted(Comparator.comparing(Skill::getName))
            .map(this::toResourceSkill)
            .toList();
    }

    default ResourceSkill toResourceSkill(Skill skill) {
        return new ResourceSkill(skill.getId(), skill.getName());
    }
}
