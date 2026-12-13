package com.foliopro.api.etf;

import com.foliopro.api.watchlist.WatchlistMarket;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/** A group of ETFs on the ETF page: a type such as Large cap or Index, or a sector. Each market has its own. */
@Entity
@Table(name = "etf_categories")
public class EtfCategoryEntity {
    public static final String TYPE = "TYPE";
    public static final String SECTOR = "SECTOR";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** {@link WatchlistMarket#US} or {@link WatchlistMarket#INDIA}. */
    @Column(name = "market", nullable = false, length = 10)
    private String market;

    /** {@link #TYPE} or {@link #SECTOR}. */
    @Column(name = "kind", nullable = false, length = 10)
    private String kind;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "description", length = 500)
    private String description;

    /** 1 is the top of its kind's list. */
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected EtfCategoryEntity() {
    }

    public EtfCategoryEntity(String market, String kind, String name, String description, int sortOrder) {
        this.market = market;
        this.kind = kind;
        this.name = name;
        this.description = description;
        this.sortOrder = sortOrder;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getMarket() { return market; }
    public String getKind() { return kind; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
