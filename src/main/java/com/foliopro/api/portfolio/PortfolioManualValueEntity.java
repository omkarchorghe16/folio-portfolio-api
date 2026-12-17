package com.foliopro.api.portfolio;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** An asset type for which the user's typed amount is used instead of the value of their holdings. */
@Entity
@Table(name = "portfolio_manual_values")
public class PortfolioManualValueEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "country", nullable = false, length = 10)
    private String country;

    @Column(name = "asset_type", nullable = false, length = 40)
    private String assetType;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected PortfolioManualValueEntity() {
    }

    public PortfolioManualValueEntity(Long userId, String country, String assetType) {
        this.userId = userId;
        this.country = country;
        this.assetType = assetType;
        this.createdAt = LocalDateTime.now();
    }

    public String getAssetType() {
        return assetType;
    }
}
