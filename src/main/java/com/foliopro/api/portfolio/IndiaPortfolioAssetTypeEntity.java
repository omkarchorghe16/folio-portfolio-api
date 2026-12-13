package com.foliopro.api.portfolio;

import com.foliopro.api.watchlist.WatchlistMarket;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "portfolio_asset_types_india")
public class IndiaPortfolioAssetTypeEntity extends PortfolioAssetTypeEntity {
    public IndiaPortfolioAssetTypeEntity() {
        super(WatchlistMarket.INDIA);
    }
}
