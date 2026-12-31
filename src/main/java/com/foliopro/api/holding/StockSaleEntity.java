package com.foliopro.api.holding;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Shares of a stock or ETF that were sold, with what is needed to put them back when the sale is removed. */
@Entity
@Table(name = "stock_sales")
public class StockSaleEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(nullable = false, updatable = false, length = 10)
    private String country;

    @Column(nullable = false, updatable = false, length = 20)
    private String symbol;

    @Column(nullable = false, updatable = false, length = 160)
    private String name;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "asset_type", nullable = false, updatable = false, length = 10)
    private StockHoldingAssetType assetType;

    @Column(updatable = false, length = 100)
    private String sector;

    @Column(name = "sale_date", nullable = false)
    private LocalDate saleDate;

    /** Null when the user did not give it. */
    @Column(name = "bought_date")
    private LocalDate boughtDate;

    @Column(nullable = false, precision = 24, scale = 8)
    private BigDecimal quantity;

    /** What one of the sold shares had cost. */
    @Column(name = "average_cost", nullable = false, precision = 20, scale = 6)
    private BigDecimal averageCost;

    /** Received for all of them, in the market's currency. */
    @Column(nullable = false, precision = 20, scale = 2)
    private BigDecimal amount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected StockSaleEntity() {
    }

    public StockSaleEntity(StockHoldingEntity holding) {
        this.userId = holding.getUserId();
        this.country = holding.getCountry();
        this.symbol = holding.getSymbol();
        this.name = holding.getName();
        this.assetType = holding.getAssetType();
        this.sector = holding.getSector();
        this.createdAt = LocalDateTime.now();
    }

    public void change(StockSaleDtos.StockSaleChangeRequest values, BigDecimal averageCostOfSold) {
        this.saleDate = values.saleDate();
        this.boughtDate = values.boughtDate();
        this.quantity = values.quantity();
        this.amount = values.amount();
        this.averageCost = averageCostOfSold;
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getCountry() { return country; }
    public String getSymbol() { return symbol; }
    public String getName() { return name; }
    public StockHoldingAssetType getAssetType() { return assetType; }
    public String getSector() { return sector; }
    public LocalDate getSaleDate() { return saleDate; }
    public LocalDate getBoughtDate() { return boughtDate; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getAverageCost() { return averageCost; }
    public BigDecimal getAmount() { return amount; }
}
