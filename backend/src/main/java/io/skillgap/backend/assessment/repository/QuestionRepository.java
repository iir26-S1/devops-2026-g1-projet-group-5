package io.skillgap.backend.assessment.repository;

import io.skillgap.backend.assessment.domain.Question;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    long countBySkillId(Long skillId);

    boolean existsBySkillIdAndPrompt(Long skillId, String prompt);

    @EntityGraph(attributePaths = {"choices", "skill"})
    @Query("""
        select distinct q from Question q
        where (:skillId is null or q.skill.id = :skillId)
          and (:difficulty is null or q.difficulty = :difficulty)
        order by q.id
        """)
    List<Question> findAdminQuestions(@Param("skillId") Long skillId, @Param("difficulty") Integer difficulty);

    @EntityGraph(attributePaths = {"choices", "skill"})
    @Query("select q from Question q where q.id = :id")
    Optional<Question> findDetailById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Question q where q.id = :id")
    Optional<Question> findForUpdate(@Param("id") Long id);

    @Query("""
        select distinct q from Question q
        join fetch q.skill
        left join fetch q.choices
        where q.skill.id in :skillIds and q.skill.active = true
        order by q.skill.id, q.id
        """)
    List<Question> findForAssessment(@Param("skillIds") List<Long> skillIds);
}
