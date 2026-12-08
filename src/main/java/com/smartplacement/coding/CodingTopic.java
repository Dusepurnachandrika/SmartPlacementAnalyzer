package com.smartplacement.coding;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(
        name = "coding_topics",
        uniqueConstraints = {
            @UniqueConstraint(name = "uk_coding_topics_name", columnNames = "name"),
            @UniqueConstraint(name = "uk_coding_topics_identifier", columnNames = "normalized_identifier")
        }
)
public class CodingTopic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 80)
    @Column(nullable = false, length = 80)
    private String name;

    @NotBlank
    @Size(max = 80)
    @Column(name = "normalized_identifier", nullable = false, length = 80)
    private String normalizedIdentifier;

    @ManyToMany(mappedBy = "topics", fetch = FetchType.LAZY)
    @OrderBy("title ASC")
    private Set<CodingProblem> problems = new LinkedHashSet<>();

    protected CodingTopic() {
    }

    public CodingTopic(String name, String normalizedIdentifier) {
        this.name = name;
        this.normalizedIdentifier = normalizedIdentifier;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getNormalizedIdentifier() {
        return normalizedIdentifier;
    }

    public Set<CodingProblem> getProblems() {
        return problems;
    }
}
