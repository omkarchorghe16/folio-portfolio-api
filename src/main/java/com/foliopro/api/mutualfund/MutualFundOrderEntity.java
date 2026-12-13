package com.foliopro.api.mutualfund;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** The place of a category, or of a fund in its category, in the user's own order on the Mutual Funds page. */
@Entity
@Table(name = "mutual_fund_orders")
public class MutualFundOrderEntity {
    /** The scope of the order of the categories; any other scope is a category key. */
    public static final String CATEGORIES = "CATEGORIES";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "scope", nullable = false, length = 120)
    private String scope;

    @Column(name = "item_key", nullable = false, length = 120)
    private String itemKey;

    /** 1 is the top. */
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected MutualFundOrderEntity() {
    }

    public MutualFundOrderEntity(Long userId, String scope, String itemKey, int sortOrder) {
        this.userId = userId;
        this.scope = scope;
        this.itemKey = itemKey;
        this.sortOrder = sortOrder;
        this.updatedAt = LocalDateTime.now();
    }

    public String getScope() {
        return scope;
    }

    public String getItemKey() {
        return itemKey;
    }
}
