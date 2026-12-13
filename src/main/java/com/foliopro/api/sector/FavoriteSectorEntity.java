package com.foliopro.api.sector;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** A research sector a user marked as favorite. Each market has its own table. */
@MappedSuperclass
public abstract class FavoriteSectorEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** ID in the market's research sector table of folio-market-feed-svc. */
    @Column(name = "sector_id", nullable = false)
    private Integer sectorId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected FavoriteSectorEntity() {
    }

    protected FavoriteSectorEntity(Long userId, Integer sectorId) {
        this.userId = userId;
        this.sectorId = sectorId;
        this.createdAt = LocalDateTime.now();
    }

    public Integer getSectorId() {
        return sectorId;
    }
}
