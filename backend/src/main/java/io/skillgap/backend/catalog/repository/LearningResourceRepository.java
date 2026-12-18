package io.skillgap.backend.catalog.repository;

import io.skillgap.backend.catalog.domain.LearningResource;
import io.skillgap.backend.catalog.domain.ResourceDifficulty;
import io.skillgap.backend.catalog.domain.ResourceType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LearningResourceRepository extends JpaRepository<LearningResource, Long> {

    List<LearningResource> findByCatalogCourseIdIn(Collection<String> courseIds);

    List<LearningResource> findByCatalogCourseIdInOrUrlIn(Collection<String> courseIds, Collection<String> urls);

    boolean existsByUrlIgnoreCase(String url);

    boolean existsByUrlIgnoreCaseAndIdNot(String url, Long id);

    Optional<LearningResource> findByUrlIgnoreCase(String url);

    Page<LearningResource> findByActiveTrue(Pageable pageable);

    @Query("""
        SELECT r FROM LearningResource r
        WHERE (:search IS NULL
               OR LOWER(r.title) LIKE :search ESCAPE '!'
               OR LOWER(r.provider) LIKE :search ESCAPE '!'
               OR LOWER(COALESCE(r.description, '')) LIKE :search ESCAPE '!'
               OR EXISTS (SELECT 1 FROM r.skills s WHERE LOWER(s.name) LIKE :search ESCAPE '!'))
          AND (:type IS NULL OR r.type = :type)
          AND (:difficulty IS NULL OR r.difficulty = :difficulty)
          AND (:active IS NULL OR r.active = :active)
        """)
    Page<LearningResource> search(
        @Param("search") String search,
        @Param("type") ResourceType type,
        @Param("difficulty") ResourceDifficulty difficulty,
        @Param("active") Boolean active,
        Pageable pageable
    );

    @Query("SELECT DISTINCT r FROM LearningResource r LEFT JOIN FETCH r.skills WHERE r.id IN :ids")
    List<LearningResource> findWithSkillsByIdIn(@Param("ids") Collection<Long> ids);
}
