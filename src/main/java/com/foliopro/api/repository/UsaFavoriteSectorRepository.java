package com.foliopro.api.repository;

import com.foliopro.api.model.UsaFavoriteSectorEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UsaFavoriteSectorRepository extends JpaRepository<UsaFavoriteSectorEntity, Long> {
    List<UsaFavoriteSectorEntity> findByUserIdOrderBySectorIdAsc(Long userId);

    boolean existsByUserIdAndSectorId(Long userId, Integer sectorId);

    void deleteByUserIdAndSectorId(Long userId, Integer sectorId);
}
