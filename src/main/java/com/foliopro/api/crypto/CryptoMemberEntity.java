package com.foliopro.api.crypto;

import jakarta.persistence.*;

/** A coin in a group, and its place there (1 is the top). */
@Entity
@Table(name = "crypto_category_members")
public class CryptoMemberEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(name = "coin_id", nullable = false)
    private Long coinId;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected CryptoMemberEntity() {
    }

    public CryptoMemberEntity(Long categoryId, Long coinId, int sortOrder) {
        this.categoryId = categoryId;
        this.coinId = coinId;
        this.sortOrder = sortOrder;
    }

    public Long getCategoryId() { return categoryId; }
    public Long getCoinId() { return coinId; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
