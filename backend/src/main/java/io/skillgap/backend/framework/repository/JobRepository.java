package io.skillgap.backend.framework.repository;

import io.skillgap.backend.framework.domain.Job;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JobRepository extends JpaRepository<Job, Long> {

    boolean existsByTitleIgnoreCase(String title);

    boolean existsByTitleIgnoreCaseAndIdNot(String title, Long id);

    Optional<Job> findByTitleIgnoreCase(String title);

    @Query("SELECT DISTINCT j FROM Job j LEFT JOIN FETCH j.skills s LEFT JOIN FETCH s.skill WHERE j.active = true ORDER BY j.title ASC")
    List<Job> findActiveWithSkills();

    @Query("SELECT DISTINCT j FROM Job j LEFT JOIN FETCH j.skills s LEFT JOIN FETCH s.skill ORDER BY j.title ASC")
    List<Job> findAllWithSkills();

    @Query("SELECT j FROM Job j LEFT JOIN FETCH j.skills s LEFT JOIN FETCH s.skill WHERE j.id = :id")
    Optional<Job> findByIdWithSkills(@Param("id") Long id);

    @Query("SELECT j FROM Job j LEFT JOIN FETCH j.skills s LEFT JOIN FETCH s.skill WHERE j.id = :id AND j.active = true")
    Optional<Job> findActiveByIdWithSkills(@Param("id") Long id);
}
