package io.skillgap.backend.catalog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.skillgap.backend.catalog.domain.LearningResource;
import io.skillgap.backend.catalog.domain.ResourceAccessType;
import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import io.skillgap.backend.catalog.domain.ResourceType;
import io.skillgap.backend.catalog.mapper.LearningResourceMapper;
import io.skillgap.backend.catalog.repository.LearningResourceRepository;
import io.skillgap.backend.catalog.web.dto.ResourceFilter;
import io.skillgap.backend.catalog.web.dto.ResourceRequest;
import io.skillgap.backend.catalog.web.dto.ResourceResponse;
import io.skillgap.backend.common.error.DuplicateResourceException;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.service.FrameworkService;
import jakarta.persistence.EntityNotFoundException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class LearningResourceServiceTest {

    @Mock
    private LearningResourceRepository resources;

    @Mock
    private FrameworkService framework;

    private LearningResourceService service;

    private Skill docker;

    @BeforeEach
    void setUp() {
        LearningResourceMapper mapper = Mappers.getMapper(LearningResourceMapper.class);
        service = new LearningResourceService(resources, framework, mapper);
        docker = new Skill("Docker", "Platform", "Containers");
    }

    private ResourceRequest request(String url) {
        return new ResourceRequest(
            "Docker Guide",
            url,
            "Docker Inc.",
            "Containers explained",
            ResourceType.DOCUMENTATION,
            ResourceDifficulty.BEGINNER,
            "EN",
            ResourceAccessType.FREE,
            6,
            List.of(1L)
        );
    }

    @Test
    void create_persistsResourceWhenUrlIsUnique() {
        when(resources.existsByUrlIgnoreCase(any())).thenReturn(false);
        when(framework.requireActiveSkills(anyCollection())).thenReturn(skillsOf(docker));
        when(resources.save(any(LearningResource.class))).thenAnswer(invocation -> {
            LearningResource saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        ResourceResponse response = service.create(request("https://docs.docker.com/get-started/"));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.title()).isEqualTo("Docker Guide");
        assertThat(response.url()).isEqualTo("https://docs.docker.com/get-started");
        assertThat(response.language()).isEqualTo("en");
        assertThat(response.active()).isTrue();
        assertThat(response.verificationDate()).isNotNull();
        assertThat(response.skills()).singleElement()
            .satisfies(skill -> assertThat(skill.name()).isEqualTo("Docker"));
        verify(resources).save(any(LearningResource.class));
    }

    @Test
    void create_rejectsDuplicateUrl() {
        when(resources.existsByUrlIgnoreCase("https://docs.docker.com/get-started")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request("https://docs.docker.com/get-started/")))
            .isInstanceOf(DuplicateResourceException.class)
            .hasMessageContaining("already exists");

        verify(resources).existsByUrlIgnoreCase("https://docs.docker.com/get-started");
        verify(resources, never()).save(any(LearningResource.class));
    }

    @Test
    void create_rejectsNonHttpScheme() {
        assertThatThrownBy(() -> service.create(request("ftp://example.com/resource")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("HTTP");

        verify(resources, never()).save(any(LearningResource.class));
    }

    @Test
    void create_rejectsUrlWithoutHost() {
        assertThatThrownBy(() -> service.create(request("not-a-url")))
            .isInstanceOf(IllegalArgumentException.class);

        verify(resources, never()).save(any(LearningResource.class));
    }

    @Test
    void create_rejectsMalformedUri() {
        assertThatThrownBy(() -> service.create(request("https://exa mple.com/a b")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("valid URI");

        verify(resources, never()).save(any(LearningResource.class));
    }

    @Test
    void create_normalizesTrailingSlashOnUrl() {
        when(resources.existsByUrlIgnoreCase(any())).thenReturn(false);
        when(framework.requireActiveSkills(anyCollection())).thenReturn(skillsOf(docker));
        when(resources.save(any(LearningResource.class))).thenAnswer(invocation -> {
            LearningResource saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        ResourceResponse response = service.create(request("https://docs.docker.com/get-started/"));

        assertThat(response.url()).isEqualTo("https://docs.docker.com/get-started");
        verify(resources).save(any(LearningResource.class));
    }

    @Test
    void create_preservesQueryStringWhenNormalizingUrl() {
        when(resources.existsByUrlIgnoreCase(any())).thenReturn(false);
        when(framework.requireActiveSkills(anyCollection())).thenReturn(skillsOf(docker));
        when(resources.save(any(LearningResource.class))).thenAnswer(invocation -> {
            LearningResource saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        ResourceResponse response = service.create(request("https://docs.docker.com/search/?q=containers"));

        assertThat(response.url()).isEqualTo("https://docs.docker.com/search?q=containers");
    }

    @Test
    void create_preservesFragmentWhenNormalizingUrl() {
        when(resources.existsByUrlIgnoreCase(any())).thenReturn(false);
        when(framework.requireActiveSkills(anyCollection())).thenReturn(skillsOf(docker));
        when(resources.save(any(LearningResource.class))).thenAnswer(invocation -> {
            LearningResource saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        ResourceResponse response = service.create(request("https://docs.docker.com/search///?lang=en#intro"));

        assertThat(response.url()).isEqualTo("https://docs.docker.com/search?lang=en#intro");
    }

    @Test
    void create_normalizesMultipleTrailingSlashes() {
        when(resources.existsByUrlIgnoreCase(any())).thenReturn(false);
        when(framework.requireActiveSkills(anyCollection())).thenReturn(skillsOf(docker));
        when(resources.save(any(LearningResource.class))).thenAnswer(invocation -> {
            LearningResource saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        ResourceResponse response = service.create(request("https://docs.docker.com/get-started///"));

        assertThat(response.url()).isEqualTo("https://docs.docker.com/get-started");
    }

    @Test
    void create_keepsRootUrlUntouched() {
        when(resources.existsByUrlIgnoreCase(any())).thenReturn(false);
        when(framework.requireActiveSkills(anyCollection())).thenReturn(skillsOf(docker));
        when(resources.save(any(LearningResource.class))).thenAnswer(invocation -> {
            LearningResource saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        ResourceResponse response = service.create(request("https://docs.docker.com/"));

        assertThat(response.url()).isEqualTo("https://docs.docker.com/");
    }

    @Test
    void create_normalizesBlankDescriptionToNull() {
        when(resources.existsByUrlIgnoreCase(any())).thenReturn(false);
        when(framework.requireActiveSkills(anyCollection())).thenReturn(skillsOf(docker));
        when(resources.save(any(LearningResource.class))).thenAnswer(invocation -> {
            LearningResource saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        ResourceRequest blankDescription = new ResourceRequest(
            "Docker Guide",
            "https://docs.docker.com/get-started/",
            "Docker Inc.",
            "   ",
            ResourceType.DOCUMENTATION,
            ResourceDifficulty.BEGINNER,
            "EN",
            ResourceAccessType.FREE,
            6,
            List.of(1L)
        );

        ResourceResponse response = service.create(blankDescription);

        assertThat(response.description()).isNull();
    }

    @Test
    void update_rejectsUrlOwnedByAnotherResource() {
        LearningResource existing = existingResource();
        when(resources.findById(5L)).thenReturn(Optional.of(existing));
        when(resources.existsByUrlIgnoreCaseAndIdNot(any(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.update(5L, request("https://docs.docker.com/get-started/")))
            .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void update_refreshesVerificationDateAndSkillLinks() {
        LearningResource existing = existingResource();
        when(resources.findById(5L)).thenReturn(Optional.of(existing));
        when(resources.existsByUrlIgnoreCaseAndIdNot(any(), any())).thenReturn(false);
        when(framework.requireActiveSkills(anyCollection())).thenReturn(skillsOf(
            new Skill("Kubernetes", "Platform", "Orchestration")
        ));

        ResourceResponse response = service.update(5L, request("https://kubernetes.io/docs/"));

        assertThat(response.url()).isEqualTo("https://kubernetes.io/docs");
        assertThat(response.verificationDate()).isNotNull();
        assertThat(response.skills()).singleElement()
            .satisfies(skill -> assertThat(skill.name()).isEqualTo("Kubernetes"));
    }

    @Test
    void update_failsWhenResourceMissing() {
        when(resources.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, request("https://docs.docker.com/")))
            .isInstanceOf(EntityNotFoundException.class)
            .hasMessageContaining("not found");
    }

    @Test
    void status_togglesActiveFlag() {
        LearningResource existing = existingResource();
        when(resources.findById(5L)).thenReturn(Optional.of(existing));

        ResourceResponse response = service.status(5L, false);

        assertThat(response.active()).isFalse();
        assertThat(existing.isActive()).isFalse();
    }

    @Test
    void publicResources_returnsPagedActiveEntries() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by("title"));
        when(resources.findByActiveTrue(pageable))
            .thenReturn(new PageImpl<>(List.of(existingResource()), pageable, 1));

        Page<ResourceResponse> result = service.publicResources(pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getNumber()).isZero();
        assertThat(result.getSize()).isEqualTo(10);
        assertThat(result.getContent()).singleElement()
            .satisfies(resource -> assertThat(resource.active()).isTrue());
        verify(resources).findByActiveTrue(pageable);
    }

    @Test
    void adminResources_forwardsPageableToRepository() {
        Pageable pageable = PageRequest.of(1, 5, Sort.by("title").ascending());
        when(resources.search(null, null, null, null, pageable))
            .thenReturn(new PageImpl<>(List.of(existingResource()), pageable, 20));

        Page<ResourceResponse> result = service.adminResources(pageable, emptyFilter());

        assertThat(result.getTotalElements()).isEqualTo(20);
        assertThat(result.getTotalPages()).isEqualTo(4);
        assertThat(result.getNumber()).isEqualTo(1);
        assertThat(result.getSize()).isEqualTo(5);
        verify(resources).search(null, null, null, null, pageable);
    }

    @Test
    void adminResources_lowercasesAndWrapsSearchTerm() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by("title"));
        when(resources.search("%terraform%", null, null, null, pageable))
            .thenReturn(new PageImpl<>(List.of(existingResource()), pageable, 1));

        service.adminResources(pageable, new ResourceFilter("  TerraForm  ", null, null, null));

        verify(resources).search("%terraform%", null, null, null, pageable);
    }

    @Test
    void adminResources_escapesLikeWildcardCharactersInSearch() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by("title"));
        when(resources.search("%100!%!_ ready!!%", null, null, null, pageable))
            .thenReturn(new PageImpl<>(List.of(existingResource()), pageable, 1));

        service.adminResources(pageable, new ResourceFilter("100%_ Ready!", null, null, null));

        verify(resources).search("%100!%!_ ready!!%", null, null, null, pageable);
    }

    @Test
    void adminResources_normalizesBlankSearchToNull() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by("title"));
        when(resources.search(null, null, null, null, pageable))
            .thenReturn(new PageImpl<>(List.of(existingResource()), pageable, 1));

        service.adminResources(pageable, new ResourceFilter("   ", null, null, null));

        verify(resources).search(null, null, null, null, pageable);
    }

    @Test
    void adminResources_forwardsTypeDifficultyAndActiveFilters() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by("title"));
        ResourceFilter filter = new ResourceFilter(
            null,
            ResourceType.WORKSHOP,
            ResourceDifficulty.ADVANCED,
            Boolean.FALSE
        );
        when(resources.search(null, ResourceType.WORKSHOP, ResourceDifficulty.ADVANCED, Boolean.FALSE, pageable))
            .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        Page<ResourceResponse> result = service.adminResources(pageable, filter);

        assertThat(result.getContent()).isEmpty();
        verify(resources).search(null, ResourceType.WORKSHOP, ResourceDifficulty.ADVANCED, Boolean.FALSE, pageable);
    }

    private ResourceFilter emptyFilter() {
        return new ResourceFilter(null, null, null, null);
    }

    private LearningResource existingResource() {
        return new LearningResource(
            "Docker Guide",
            "https://docs.docker.com/get-started/",
            "Docker Inc.",
            "Containers explained",
            ResourceType.DOCUMENTATION,
            ResourceDifficulty.BEGINNER,
            "en",
            ResourceAccessType.FREE,
            6,
            skillsOf(docker)
        );
    }

    private Set<Skill> skillsOf(Skill skill) {
        return new LinkedHashSet<>(List.of(skill));
    }
}
