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

@Entity
@Table(
        name = "coding_problem_test_cases",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_coding_problem_test_cases_order",
                columnNames = {"problem_id", "test_order"}
        )
)
public class CodingProblemTestCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "problem_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_coding_problem_test_cases_problem"))
    private CodingProblem problem;

    @Column(name = "test_order", nullable = false)
    private int testOrder;

    @Column(name = "stdin", nullable = false, columnDefinition = "TEXT")
    private String stdin;

    @Column(name = "expected_output", nullable = false, columnDefinition = "TEXT")
    private String expectedOutput;

    @Column(name = "is_hidden", nullable = false)
    private boolean hidden = true;

    protected CodingProblemTestCase() {
    }

    public CodingProblemTestCase(CodingProblem problem, int testOrder, String stdin, String expectedOutput) {
        this.problem = problem;
        this.testOrder = testOrder;
        this.stdin = stdin;
        this.expectedOutput = expectedOutput;
    }

    public int getTestOrder() {
        return testOrder;
    }

    public String getStdin() {
        return stdin;
    }

    public String getExpectedOutput() {
        return expectedOutput;
    }

    public boolean isHidden() {
        return hidden;
    }
}
