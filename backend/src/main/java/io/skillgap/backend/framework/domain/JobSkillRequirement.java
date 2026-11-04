package io.skillgap.backend.framework.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "job_skill_requirements",
    uniqueConstraints = @UniqueConstraint(columnNames = {"job_id", "skill_id"})
)
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class JobSkillRequirement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @Column(nullable = false)
    private int targetLevel;

    public JobSkillRequirement(Job job, Skill skill, int targetLevel) {
        this.job = job;
        this.skill = skill;
        setTargetLevel(targetLevel);
    }

    public void setTargetLevel(int targetLevel) {
        if (targetLevel < 1 || targetLevel > 5) {
            throw new IllegalArgumentException("targetLevel must be between 1 and 5");
        }
        this.targetLevel = targetLevel;
    }
}
