package com.foliopro.api.mutualfund;

import com.foliopro.api.mutualfund.MutualFundPurchaseDtos.MutualFundPurchaseChangeRequest;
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

/** One investment in a mutual fund, a lump sum or a SIP. Its value and a SIP's instalments are calculated and not stored. */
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

    /** Null when the user did not say. */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "investment_type", length = 10)
    private MutualFundInvestmentType investmentType;

    /** The day of the lump sum or of the first SIP instalment; null when not known. */
    @Column(name = "purchase_date")
    private LocalDate purchaseDate;

    /** For a SIP the total up to totalsDate; null when it is to be worked out from the instalments. */
    @Column(precision = 20, scale = 2)
    private BigDecimal amount;

    /** Null when the user does not know them. */
    @Column(precision = 20, scale = 4)
    private BigDecimal units;

    /** Rupees per month. */
    @Column(name = "sip_amount", precision = 20, scale = 2)
    private BigDecimal sipAmount;

    /** Null while the SIP runs. */
    @Column(name = "sip_end_date")
    private LocalDate sipEndDate;

    @Column(name = "totals_date")
    private LocalDate totalsDate;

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

    public void change(MutualFundPurchaseChangeRequest values) {
        this.planType = values.planType();
        this.investmentType = values.investmentType();
        this.purchaseDate = values.purchaseDate();
        this.amount = values.amount();
        this.units = values.units();
        this.sipAmount = values.sipAmount();
        this.sipEndDate = values.sipEndDate();
        this.totalsDate = values.totalsDate();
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

    public MutualFundInvestmentType getInvestmentType() {
        return investmentType;
    }

    public BigDecimal getSipAmount() {
        return sipAmount;
    }

    public LocalDate getSipEndDate() {
        return sipEndDate;
    }

    public LocalDate getTotalsDate() {
        return totalsDate;
    }
}
