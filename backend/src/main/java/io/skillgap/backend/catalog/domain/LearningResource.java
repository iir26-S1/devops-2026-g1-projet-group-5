package io.skillgap.backend.catalog.domain;

import io.skillgap.backend.framework.domain.Skill;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "learning_resources", uniqueConstraints = @UniqueConstraint(columnNames = "url"))
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LearningResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String catalogCourseId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 2048)
    private String url;

    @Column(nullable = false, length = 120)
    private String provider;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ResourceType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ResourceDifficulty difficulty;

    @Column(nullable = false, length = 8)
    private String language;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ResourceAccessType accessType;

    @Column(nullable = false)
    private int estimatedHours;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private LocalDate verificationDate;

    @ManyToMany
    @JoinTable(
        name = "learning_resource_skills",
        joinColumns = @JoinColumn(name = "resource_id"),
        inverseJoinColumns = @JoinColumn(name = "skill_id")
    )
    private Set<Skill> skills = new LinkedHashSet<>();

    public LearningResource(
        String title,
        String url,
        String provider,
        String description,
        ResourceType type,
        ResourceDifficulty difficulty,
        String language,
        ResourceAccessType accessType,
        int estimatedHours,
        Set<Skill> skills
    ) {
        this.title = title;
        this.url = url;
        this.provider = provider;
        this.description = description;
        this.type = type;
        this.difficulty = difficulty;
        this.language = language;
        this.accessType = accessType;
        this.estimatedHours = estimatedHours;
        this.skills = new LinkedHashSet<>(skills);
        this.active = true;
        this.verificationDate = LocalDate.now();
    }

    public void update(
        String title,
        String url,
        String provider,
        String description,
        ResourceType type,
        ResourceDifficulty difficulty,
        String language,
        ResourceAccessType accessType,
        int estimatedHours,
        Set<Skill> skills
    ) {
        this.title = title;
        this.url = url;
        this.provider = provider;
        this.description = description;
        this.type = type;
        this.difficulty = difficulty;
        this.language = language;
        this.accessType = accessType;
        this.estimatedHours = estimatedHours;
        this.skills = new LinkedHashSet<>(skills);
        this.verificationDate = LocalDate.now();
    }
}
