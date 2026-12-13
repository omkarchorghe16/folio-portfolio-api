package com.foliopro.api.ipo;

import com.foliopro.api.watchlist.WatchlistMarket;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/** An IPO a user marked as favorite. */
@Entity
@Table(name = "favorite_ipos")
public class FavoriteIpoEntity {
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

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected FavoriteIpoEntity() {
    }

    public FavoriteIpoEntity(Long userId, String market, String ipoId) {
        this.userId = userId;
        this.market = market;
        this.ipoId = ipoId;
        this.createdAt = LocalDateTime.now();
    }

    public String getIpoId() {
        return ipoId;
    }
}
