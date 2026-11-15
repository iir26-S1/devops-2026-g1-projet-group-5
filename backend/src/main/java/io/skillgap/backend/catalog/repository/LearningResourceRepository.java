package io.skillgap.backend.catalog.repository;

import io.skillgap.backend.catalog.domain.LearningResource;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LearningResourceRepository extends JpaRepository<LearningResource, Long> {

    boolean existsByUrlIgnoreCase(String url);

    boolean existsByUrlIgnoreCaseAndIdNot(String url, Long id);

    Optional<LearningResource> findByUrlIgnoreCase(String url);

    Page<LearningResource> findByActiveTrue(Pageable pageable);

    @Query("SELECT DISTINCT r FROM LearningResource r LEFT JOIN FETCH r.skills WHERE r.id IN :ids")
    List<LearningResource> findWithSkillsByIdIn(@Param("ids") Collection<Long> ids);
}
