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
        name = "coding_problem_hints",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_coding_problem_hints_order",
                columnNames = {"problem_id", "hint_order"}
        )
)
public class CodingProblemHint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "problem_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_coding_problem_hints_problem")
    )
    private CodingProblem problem;

    @Positive
    @Column(name = "hint_order", nullable = false)
    private int hintOrder;

    @NotBlank
    @Size(max = 2000)
    @Column(name = "hint_text", nullable = false, columnDefinition = "TEXT")
    private String text;

    protected CodingProblemHint() {
    }

    public Long getId() {
        return id;
    }

    public int getHintOrder() {
        return hintOrder;
    }

    public String getText() {
        return text;
    }
}
