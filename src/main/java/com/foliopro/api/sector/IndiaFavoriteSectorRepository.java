package com.foliopro.api.sector;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IndiaFavoriteSectorRepository extends JpaRepository<IndiaFavoriteSectorEntity, Long> {
    List<IndiaFavoriteSectorEntity> findByUserIdOrderBySectorIdAsc(Long userId);

    boolean existsByUserIdAndSectorId(Long userId, Integer sectorId);

    void deleteByUserIdAndSectorId(Long userId, Integer sectorId);
}
