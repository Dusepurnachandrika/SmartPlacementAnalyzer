package com.smartplacement.coding;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(
        name = "coding_problems",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_coding_problems_slug",
                columnNames = "slug"
        )
)
public class CodingProblem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 160)
    @Column(nullable = false, length = 160)
    private String title;

    @NotBlank
    @Size(max = 180)
    @Column(nullable = false, length = 180)
    private String slug;

    @NotBlank
    @Column(nullable = false, columnDefinition = "TEXT")
    private String statement;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private CodingDifficulty difficulty;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "platform_reference", nullable = false, length = 24)
    private CodingPlatformReference platformReference;

    @Size(max = 512)
    @Column(name = "external_url", length = 512)
    private String externalUrl;

    @NotBlank
    @Column(name = "constraints_text", nullable = false, columnDefinition = "TEXT")
    private String constraints;

    @NotBlank
    @Column(name = "input_description", nullable = false, columnDefinition = "TEXT")
    private String inputDescription;

    @NotBlank
    @Column(name = "output_description", nullable = false, columnDefinition = "TEXT")
    private String outputDescription;

    @Column(name = "is_published", nullable = false)
    private boolean published = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "coding_problem_topics",
            joinColumns = @JoinColumn(
                    name = "problem_id",
                    nullable = false,
                    foreignKey = @ForeignKey(name = "fk_coding_problem_topics_problem")
            ),
            inverseJoinColumns = @JoinColumn(
                    name = "topic_id",
                    nullable = false,
                    foreignKey = @ForeignKey(name = "fk_coding_problem_topics_topic")
            )
    )
    @OrderBy("name ASC")
    private Set<CodingTopic> topics = new LinkedHashSet<>();

    @OneToMany(
            mappedBy = "problem",
            fetch = FetchType.LAZY,
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("exampleOrder ASC")
    private Set<CodingProblemExample> examples = new LinkedHashSet<>();

    @OneToMany(
            mappedBy = "problem",
            fetch = FetchType.LAZY,
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("hintOrder ASC")
    private Set<CodingProblemHint> hints = new LinkedHashSet<>();

    @OneToMany(
            mappedBy = "problem",
            fetch = FetchType.LAZY,
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("testOrder ASC")
    private Set<CodingProblemTestCase> testCases = new LinkedHashSet<>();

    public CodingProblem() {
    }

    @PrePersist
    void setTimestampsBeforeInsert() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    void updateTimestampBeforeUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getSlug() {
        return slug;
    }

    public String getStatement() {
        return statement;
    }

    public CodingDifficulty getDifficulty() {
        return difficulty;
    }

    public CodingPlatformReference getPlatformReference() {
        return platformReference;
    }

    public String getExternalUrl() {
        return externalUrl;
    }

    public String getConstraints() {
        return constraints;
    }

    public String getInputDescription() {
        return inputDescription;
    }

    public String getOutputDescription() {
        return outputDescription;
    }

    public boolean isPublished() {
        return published;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public Set<CodingTopic> getTopics() {
        return topics;
    }

    public Set<CodingProblemExample> getExamples() {
        return examples;
    }

    public Set<CodingProblemHint> getHints() {
        return hints;
    }
}
