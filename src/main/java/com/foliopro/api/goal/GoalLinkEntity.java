package com.foliopro.api.goal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A holding that counts for a goal. */
@Entity
@Table(name = "goal_links")
public class GoalLinkEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "goal_id", nullable = false, updatable = false)
    private Long goalId;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(nullable = false, updatable = false, length = 10)
    private String country;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, updatable = false, length = 10)
    private GoalLinkKind kind;

    @Column(nullable = false, updatable = false, length = 40)
    private String reference;

    protected GoalLinkEntity() {
    }

    public GoalLinkEntity(GoalEntity goal, GoalLinkKind kind, String reference) {
        this.goalId = goal.getId();
        this.userId = goal.getUserId();
        this.country = goal.getCountry();
        this.kind = kind;
        this.reference = reference;
    }

    public Long getGoalId() { return goalId; }
    public String getCountry() { return country; }
    public GoalLinkKind getKind() { return kind; }
    public String getReference() { return reference; }
}
