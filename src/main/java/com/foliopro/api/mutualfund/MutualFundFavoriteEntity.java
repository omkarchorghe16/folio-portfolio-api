package com.foliopro.api.mutualfund;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** A fund or category the user starred on the Mutual Funds page. */
@Entity
@Table(name = "mutual_fund_favorites")
public class MutualFundFavoriteEntity {
    public static final String FUND = "FUND";
    public static final String CATEGORY = "CATEGORY";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** {@link #FUND} or {@link #CATEGORY}. */
    @Column(name = "item_kind", nullable = false, length = 10)
    private String itemKind;

    /** A scheme code or a category key of folio-market-feed-svc. */
    @Column(name = "item_key", nullable = false, length = 120)
    private String itemKey;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected MutualFundFavoriteEntity() {
    }

    public MutualFundFavoriteEntity(Long userId, String itemKind, String itemKey) {
        this.userId = userId;
        this.itemKind = itemKind;
        this.itemKey = itemKey;
        this.createdAt = LocalDateTime.now();
    }

    public String getItemKind() {
        return itemKind;
    }

    public String getItemKey() {
        return itemKey;
    }
}
