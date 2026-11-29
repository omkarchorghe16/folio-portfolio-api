package com.foliopro.api.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "favorite_sectors_india")
public class IndiaFavoriteSectorEntity extends FavoriteSectorEntity {
    protected IndiaFavoriteSectorEntity() {
    }

    public IndiaFavoriteSectorEntity(Long userId, Integer sectorId) {
        super(userId, sectorId);
    }
}
