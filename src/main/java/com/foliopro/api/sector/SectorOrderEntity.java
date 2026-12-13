package com.foliopro.api.sector;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** The place of a research sector in a user's own order of the list. Each market has its own table. */
@MappedSuperclass
public abstract class SectorOrderEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** ID in the market's research sector table of folio-market-feed-svc. */
    @Column(name = "sector_id", nullable = false)
    private Integer sectorId;

    /** 1 is the top of the list. */
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected SectorOrderEntity() {
    }

    protected SectorOrderEntity(Long userId, Integer sectorId, int sortOrder) {
        this.userId = userId;
        this.sectorId = sectorId;
        this.sortOrder = sortOrder;
        this.updatedAt = LocalDateTime.now();
    }

    public Integer getSectorId() {
        return sectorId;
    }
}
