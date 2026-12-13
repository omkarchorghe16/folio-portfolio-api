package com.foliopro.api.ipo;

import com.foliopro.api.watchlist.WatchlistMarket;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/** The place of an IPO in a user's own order of the IPO list. */
@Entity
@Table(name = "ipo_orders")
public class IpoOrderEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** {@link WatchlistMarket#US} or {@link WatchlistMarket#INDIA}. */
    @Column(name = "market", nullable = false, length = 10)
    private String market;

    /** The id the IPO list of folio-market-feed-svc gives the IPO. */
    @Column(name = "ipo_id", nullable = false, length = 150)
    private String ipoId;

    /** 1 is the top of the list. */
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected IpoOrderEntity() {
    }

    public IpoOrderEntity(Long userId, String market, String ipoId, int sortOrder) {
        this.userId = userId;
        this.market = market;
        this.ipoId = ipoId;
        this.sortOrder = sortOrder;
        this.updatedAt = LocalDateTime.now();
    }

    public String getIpoId() {
        return ipoId;
    }
}
