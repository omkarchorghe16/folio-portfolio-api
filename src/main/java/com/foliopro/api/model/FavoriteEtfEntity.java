package com.foliopro.api.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** An ETF a user marked as favorite. */
@Entity
@Table(name = "etf_favorites")
public class FavoriteEtfEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "etf_id", nullable = false)
    private Long etfId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected FavoriteEtfEntity() {
    }

    public FavoriteEtfEntity(Long userId, Long etfId) {
        this.userId = userId;
        this.etfId = etfId;
        this.createdAt = LocalDateTime.now();
    }

    public Long getEtfId() { return etfId; }
}
