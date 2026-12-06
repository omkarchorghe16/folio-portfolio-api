package com.foliopro.api.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** An ETF group (type) a user marked as favorite. */
@Entity
@Table(name = "etf_category_favorites")
public class FavoriteEtfCategoryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected FavoriteEtfCategoryEntity() {
    }

    public FavoriteEtfCategoryEntity(Long userId, Long categoryId) {
        this.userId = userId;
        this.categoryId = categoryId;
        this.createdAt = LocalDateTime.now();
    }
}
