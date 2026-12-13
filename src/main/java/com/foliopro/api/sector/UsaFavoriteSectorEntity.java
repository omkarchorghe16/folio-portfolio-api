package com.foliopro.api.sector;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "favorite_sectors_usa")
public class UsaFavoriteSectorEntity extends FavoriteSectorEntity {
    protected UsaFavoriteSectorEntity() {
    }

    public UsaFavoriteSectorEntity(Long userId, Integer sectorId) {
        super(userId, sectorId);
    }
}
