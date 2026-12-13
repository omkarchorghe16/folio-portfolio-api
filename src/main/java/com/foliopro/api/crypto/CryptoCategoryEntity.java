package com.foliopro.api.crypto;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** A group of coins on the Crypto page (Layer 1, DeFi, Meme coins…). It belongs to one user, with its own order and star. */
@Entity
@Table(name = "crypto_categories")
public class CryptoCategoryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "description", length = 500)
    private String description;

    /** 1 is the top of the user's list. */
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "is_favorite", nullable = false)
    private boolean favorite;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected CryptoCategoryEntity() {
    }

    public CryptoCategoryEntity(Long userId, String name, String description, int sortOrder) {
        this.userId = userId;
        this.name = name;
        this.description = description;
        this.sortOrder = sortOrder;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public boolean isFavorite() { return favorite; }
    public void setFavorite(boolean favorite) { this.favorite = favorite; }
}
