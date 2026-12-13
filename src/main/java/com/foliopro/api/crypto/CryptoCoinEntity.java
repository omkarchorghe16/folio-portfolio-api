package com.foliopro.api.crypto;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** A coin the user keeps on the Crypto page. One per user and symbol, whatever number of groups it sits in. */
@Entity
@Table(name = "crypto_coins")
public class CryptoCoinEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    /** Upper case, such as BTC. */
    @Column(name = "symbol", nullable = false, length = 30)
    private String symbol;

    @Column(name = "name", length = 200)
    private String name;

    @Column(name = "notes", length = 1000)
    private String notes;

    @Column(name = "is_favorite", nullable = false)
    private boolean favorite;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected CryptoCoinEntity() {
    }

    public CryptoCoinEntity(Long userId, String symbol, String name, String notes) {
        this.userId = userId;
        this.symbol = symbol;
        this.name = name;
        this.notes = notes;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getSymbol() { return symbol; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getNotes() { return notes; }
    public boolean isFavorite() { return favorite; }
    public void setFavorite(boolean favorite) { this.favorite = favorite; }
}
