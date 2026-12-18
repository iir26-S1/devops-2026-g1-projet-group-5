package io.skillgap.backend.catalog.service;

import io.skillgap.backend.catalog.domain.LearningResource;
import io.skillgap.backend.catalog.mapper.LearningResourceMapper;
import io.skillgap.backend.catalog.repository.LearningResourceRepository;
import io.skillgap.backend.catalog.web.dto.ResourceFilter;
import io.skillgap.backend.catalog.web.dto.ResourceRequest;
import io.skillgap.backend.catalog.web.dto.ResourceResponse;
import io.skillgap.backend.common.error.DuplicateResourceException;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.service.FrameworkService;
import jakarta.persistence.EntityNotFoundException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Optional;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class LearningResourceService {

    private final LearningResourceRepository resources;
    private final FrameworkService framework;
    private final LearningResourceMapper mapper;

    @Transactional(readOnly = true)
    public List<LearningResource> recommendedResources(List<String> courseIds) {
        return resources.findByCatalogCourseIdIn(courseIds);
    }

    @Transactional(readOnly = true)
    public Optional<LearningResource> findResource(Long id) {
        return resources.findById(id);
    }

    @Transactional(readOnly = true)
    public Page<ResourceResponse> publicResources(Pageable pageable) {
        return mapper.toResourcePage(loadSkills(resources.findByActiveTrue(pageable)));
    }

    @Transactional(readOnly = true)
    public Page<ResourceResponse> adminResources(Pageable pageable, ResourceFilter filter) {
        return mapper.toResourcePage(loadSkills(resources.search(
            toSearchPattern(filter.search()),
            filter.type(),
            filter.difficulty(),
            filter.active(),
            pageable
        )));
    }

    private Page<LearningResource> loadSkills(Page<LearningResource> page) {
        List<Long> ids = page.getContent().stream().map(LearningResource::getId).toList();
        if (!ids.isEmpty()) {
            resources.findWithSkillsByIdIn(ids);
        }
        return page;
    }

    public ResourceResponse create(ResourceRequest request) {
        String url = validateUrl(request.url());
        if (resources.existsByUrlIgnoreCase(url)) {
            throw new DuplicateResourceException("A learning resource already exists for this URL");
        }
        Set<Skill> skills = framework.requireActiveSkills(request.targetSkillIds());
        LearningResource resource = new LearningResource(
            request.title().trim(),
            url,
            request.provider().trim(),
            normalizeDescription(request.description()),
            request.type(),
            request.difficulty(),
            request.language().trim().toLowerCase(Locale.ROOT),
            request.accessType(),
            request.estimatedHours(),
            skills
        );
        return mapper.toResourceResponse(resources.save(resource));
    }

    public ResourceResponse update(Long id, ResourceRequest request) {
        LearningResource resource = requireResource(id);
        String url = validateUrl(request.url());
        if (resources.existsByUrlIgnoreCaseAndIdNot(url, id)) {
            throw new DuplicateResourceException("A learning resource already exists for this URL");
        }
        Set<Skill> skills = framework.requireActiveSkills(request.targetSkillIds());
        resource.update(
            request.title().trim(),
            url,
            request.provider().trim(),
            normalizeDescription(request.description()),
            request.type(),
            request.difficulty(),
            request.language().trim().toLowerCase(Locale.ROOT),
            request.accessType(),
            request.estimatedHours(),
            skills
        );
        return mapper.toResourceResponse(resource);
    }

    public ResourceResponse status(Long id, boolean active) {
        LearningResource resource = requireResource(id);
        resource.setActive(active);
        log.debug("Learning resource {} active status set to {}", id, active);
        return mapper.toResourceResponse(resource);
    }

    private LearningResource requireResource(Long id) {
        return resources.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Learning resource not found"));
    }

    private String validateUrl(String rawUrl) {
        String value = rawUrl.trim();
        try {
            URI uri = new URI(value);
            String scheme = uri.getScheme();
            if (scheme == null || uri.getHost() == null) {
                throw new IllegalArgumentException("Resource URL must be an absolute HTTP or HTTPS URL");
            }
            String normalizedScheme = scheme.toLowerCase(Locale.ROOT);
            if (!"http".equals(normalizedScheme) && !"https".equals(normalizedScheme)) {
                throw new IllegalArgumentException("Resource URL must use the HTTP or HTTPS scheme");
            }
            return trimTrailingSlashes(value);
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("Resource URL is not a valid URI", exception);
        }
    }

    private String trimTrailingSlashes(String value) {
        int end = value.length();
        int query = value.indexOf('?');
        int fragment = value.indexOf('#');
        if (query >= 0) {
            end = Math.min(end, query);
        }
        if (fragment >= 0) {
            end = Math.min(end, fragment);
        }
        int pathStart = value.indexOf('/', value.indexOf("://") + 3);
        if (pathStart < 0 || pathStart >= end) {
            return value;
        }
        String prefix = value.substring(0, pathStart);
        String path = value.substring(pathStart, end);
        while (path.length() > 1 && path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        return prefix + path + value.substring(end);
    }

    private String normalizeDescription(String description) {
        if (description == null) {
            return null;
        }
        String trimmed = description.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String toSearchPattern(String search) {
        if (search == null) {
            return null;
        }
        String trimmed = search.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) {
            return null;
        }
        String escaped = trimmed
            .replace("!", "!!")
            .replace("%", "!%")
            .replace("_", "!_");
        return "%" + escaped + "%";
    }
}
