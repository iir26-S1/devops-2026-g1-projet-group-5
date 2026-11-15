package io.skillgap.backend.recommendation.service;

import io.skillgap.backend.catalog.domain.LearningResource;
import io.skillgap.backend.catalog.repository.LearningResourceRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class LearningResourceCatalogReader {

    private final LearningResourceRepository resources;

    @Transactional(readOnly = true)
    public List<LearningResource> activeResources() {
        return resources.findActiveWithSkills();
    }
}
