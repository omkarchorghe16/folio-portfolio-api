package com.foliopro.api.etf;

import com.foliopro.api.watchlist.WatchlistMarket;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/** An ETF the user keeps on the ETF page. One per market and symbol, whatever number of groups it sits in. */
@Entity
@Table(name = "etf_funds")
public class EtfEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** {@link WatchlistMarket#US} or {@link WatchlistMarket#INDIA}. */
    @Column(name = "market", nullable = false, length = 10)
    private String market;

    /** Upper case, as the exchange lists it. */
    @Column(name = "symbol", nullable = false, length = 30)
    private String symbol;

    @Column(name = "name", length = 200)
    private String name;

    @Column(name = "notes", length = 1000)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected EtfEntity() {
    }

    public EtfEntity(String market, String symbol, String name, String notes) {
        this.market = market;
        this.symbol = symbol;
        this.name = name;
        this.notes = notes;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getMarket() { return market; }
    public String getSymbol() { return symbol; }
    public String getName() { return name; }
    public String getNotes() { return notes; }
    public void setName(String name) { this.name = name; }
}
