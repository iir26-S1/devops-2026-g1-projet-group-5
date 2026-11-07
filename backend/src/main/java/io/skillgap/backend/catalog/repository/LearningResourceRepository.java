package io.skillgap.backend.catalog.repository;

import io.skillgap.backend.catalog.domain.LearningResource;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LearningResourceRepository extends JpaRepository<LearningResource, Long> {

    boolean existsByUrlIgnoreCase(String url);

    boolean existsByUrlIgnoreCaseAndIdNot(String url, Long id);

    Optional<LearningResource> findByUrlIgnoreCase(String url);

    @Query("SELECT DISTINCT r FROM LearningResource r LEFT JOIN FETCH r.skills WHERE r.active = true ORDER BY r.title ASC")
    List<LearningResource> findActiveWithSkills();

    @Query("SELECT DISTINCT r FROM LearningResource r LEFT JOIN FETCH r.skills ORDER BY r.title ASC")
    List<LearningResource> findAllWithSkills();

    @Query("SELECT r FROM LearningResource r LEFT JOIN FETCH r.skills WHERE r.id = :id")
    Optional<LearningResource> findByIdWithSkills(@Param("id") Long id);
}
