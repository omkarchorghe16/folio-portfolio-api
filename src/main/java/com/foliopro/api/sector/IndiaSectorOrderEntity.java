package com.foliopro.api.sector;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "sector_orders_india")
public class IndiaSectorOrderEntity extends SectorOrderEntity {
    protected IndiaSectorOrderEntity() {
    }

    public IndiaSectorOrderEntity(Long userId, Integer sectorId, int sortOrder) {
        super(userId, sectorId, sortOrder);
    }
}
