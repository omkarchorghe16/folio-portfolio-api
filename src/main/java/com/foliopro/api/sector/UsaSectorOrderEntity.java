package com.foliopro.api.sector;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "sector_orders_usa")
public class UsaSectorOrderEntity extends SectorOrderEntity {
    protected UsaSectorOrderEntity() {
    }

    public UsaSectorOrderEntity(Long userId, Integer sectorId, int sortOrder) {
        super(userId, sectorId, sortOrder);
    }
}
