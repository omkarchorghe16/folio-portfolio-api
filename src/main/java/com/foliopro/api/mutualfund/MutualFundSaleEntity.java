package com.foliopro.api.mutualfund;

import com.foliopro.api.mutualfund.MutualFundSaleDtos.MutualFundSaleChangeRequest;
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

/** Units of a mutual fund that were sold. The purchases they came from stay as they are; cost and profit are calculated. */
@Entity
@Table(name = "mutual_fund_sales")
public class MutualFundSaleEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    /** The same code as on the purchases, for either plan. */
    @Column(name = "scheme_code", nullable = false, updatable = false, length = 20)
    private String schemeCode;

    @Column(name = "fund_name", nullable = false, updatable = false, length = 255)
    private String fundName;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "plan_type", nullable = false, updatable = false, length = 10)
    private MutualFundPlanType planType;

    @Column(name = "sale_date", nullable = false)
    private LocalDate saleDate;

    @Column(nullable = false, precision = 20, scale = 4)
    private BigDecimal units;

    /** Rupees received. */
    @Column(nullable = false, precision = 20, scale = 2)
    private BigDecimal amount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected MutualFundSaleEntity() {
    }

    public MutualFundSaleEntity(Long userId, String schemeCode, String fundName, MutualFundPlanType planType) {
        this.userId = userId;
        this.schemeCode = schemeCode;
        this.fundName = fundName;
        this.planType = planType;
        this.createdAt = LocalDateTime.now();
    }

    public void change(MutualFundSaleChangeRequest values) {
        this.saleDate = values.saleDate();
        this.units = values.units();
        this.amount = values.amount();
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

    public LocalDate getSaleDate() {
        return saleDate;
    }

    public BigDecimal getUnits() {
        return units;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
