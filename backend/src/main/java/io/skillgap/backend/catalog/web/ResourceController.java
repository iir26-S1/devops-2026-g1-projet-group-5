package io.skillgap.backend.catalog.web;

import io.skillgap.backend.catalog.service.LearningResourceService;
import io.skillgap.backend.catalog.web.dto.ResourceFilter;
import io.skillgap.backend.catalog.web.dto.ResourceRequest;
import io.skillgap.backend.catalog.web.dto.ResourceResponse;
import io.skillgap.backend.catalog.web.dto.ResourceStatusRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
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
public class ResourceController {

    private final LearningResourceService service;

    @GetMapping("/resources")
    public Page<ResourceResponse> resources(
        @PageableDefault(sort = "title") Pageable pageable
    ) {
        return service.publicResources(pageable);
    }

    @PostMapping("/resources")
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceResponse create(@Valid @RequestBody ResourceRequest request) {
        return service.create(request);
    }

    @GetMapping("/admin/resources")
    public Page<ResourceResponse> adminResources(
        @PageableDefault(sort = "title") Pageable pageable,
        @Valid @ModelAttribute ResourceFilter filter
    ) {
        return service.adminResources(pageable, filter);
    }

    @PutMapping("/resources/{id}")
    public ResourceResponse update(@PathVariable Long id, @Valid @RequestBody ResourceRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/resources/{id}")
    public ResourceResponse status(@PathVariable Long id, @Valid @RequestBody ResourceStatusRequest request) {
        return service.status(id, request.active());
    }
}
