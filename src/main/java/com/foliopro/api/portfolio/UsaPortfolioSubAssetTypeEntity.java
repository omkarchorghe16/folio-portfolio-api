package com.foliopro.api.portfolio;

import com.foliopro.api.watchlist.WatchlistMarket;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "portfolio_sub_asset_types_usa")
public class UsaPortfolioSubAssetTypeEntity extends PortfolioSubAssetTypeEntity {
    public UsaPortfolioSubAssetTypeEntity() {
        super(WatchlistMarket.US);
    }
}
