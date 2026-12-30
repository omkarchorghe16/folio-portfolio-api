package com.foliopro.api.mutualfund;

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

/** One purchase (or SIP instalment) of a mutual fund. Its value is calculated from the NAV and not stored here. */
@Entity
@Table(name = "mutual_fund_purchases")
public class MutualFundPurchaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    /** The code of the fund in folio-market-feed-svc's catalog, for either plan. */
    @Column(name = "scheme_code", nullable = false, updatable = false, length = 20)
    private String schemeCode;

    @Column(name = "fund_name", nullable = false, updatable = false, length = 255)
    private String fundName;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "plan_type", nullable = false, length = 10)
    private MutualFundPlanType planType;

    @Column(name = "purchase_date", nullable = false)
    private LocalDate purchaseDate;

    @Column(nullable = false, precision = 20, scale = 2)
    private BigDecimal amount;

    /** Null when the user does not know them. */
    @Column(precision = 20, scale = 4)
    private BigDecimal units;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected MutualFundPurchaseEntity() {
    }

    public MutualFundPurchaseEntity(Long userId, String schemeCode, String fundName) {
        this.userId = userId;
        this.schemeCode = schemeCode;
        this.fundName = fundName;
        this.createdAt = LocalDateTime.now();
    }

    public void change(MutualFundPlanType newPlanType, LocalDate newPurchaseDate, BigDecimal newAmount,
                       BigDecimal newUnits) {
        this.planType = newPlanType;
        this.purchaseDate = newPurchaseDate;
        this.amount = newAmount;
        this.units = newUnits;
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getSchemeCode() {
        return schemeCode;
    }

    public String getFundName() {
        return fundName;
    }

    public MutualFundPlanType getPlanType() {
        return planType;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getUnits() {
        return units;
    }
}
