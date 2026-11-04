package io.skillgap.backend.framework.repository;

import io.skillgap.backend.framework.domain.Skill;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkillRepository extends JpaRepository<Skill, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    Optional<Skill> findByNameIgnoreCase(String name);

    List<Skill> findByActiveTrueOrderByNameAsc();
}
