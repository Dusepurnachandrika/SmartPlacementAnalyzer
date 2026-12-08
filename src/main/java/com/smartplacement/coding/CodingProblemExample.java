package com.smartplacement.coding;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Entity
@Table(
        name = "coding_problem_examples",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_coding_problem_examples_order",
                columnNames = {"problem_id", "example_order"}
        )
)
public class CodingProblemExample {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "problem_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_coding_problem_examples_problem")
    )
    private CodingProblem problem;

    @Positive
    @Column(name = "example_order", nullable = false)
    private int exampleOrder;

    @NotBlank
    @Size(max = 10000)
    @Column(name = "input_text", nullable = false, columnDefinition = "TEXT")
    private String input;

    @NotBlank
    @Size(max = 10000)
    @Column(name = "expected_output", nullable = false, columnDefinition = "TEXT")
    private String expectedOutput;

    @Size(max = 2000)
    @Column(columnDefinition = "TEXT")
    private String explanation;

    protected CodingProblemExample() {
    }

    public Long getId() {
        return id;
    }

    public int getExampleOrder() {
        return exampleOrder;
    }

    public String getInput() {
        return input;
    }

    public String getExpectedOutput() {
        return expectedOutput;
    }

    public String getExplanation() {
        return explanation;
    }
}
