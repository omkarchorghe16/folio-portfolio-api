package com.foliopro.api.holding;

import com.foliopro.api.watchlist.WatchlistMarket;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "stock_holdings_usa")
public class UsaStockHoldingEntity extends StockHoldingEntity {
    public UsaStockHoldingEntity() {
        super(WatchlistMarket.US, "USD");
    }

    @Override
    public String getExchange() {
        return null;
    }
}
