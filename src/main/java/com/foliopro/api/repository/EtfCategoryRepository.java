package com.foliopro.api.repository;

import com.foliopro.api.model.EtfCategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EtfCategoryRepository extends JpaRepository<EtfCategoryEntity, Long> {
    /** Types first, then sectors; each in the user's order. */
    List<EtfCategoryEntity> findByMarketOrderByKindDescSortOrderAscNameAsc(String market);

    @Query("select coalesce(max(c.sortOrder), 0) from EtfCategoryEntity c where c.market = :market and c.kind = :kind")
    int findMaxSortOrder(@Param("market") String market, @Param("kind") String kind);
}
