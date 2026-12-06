package com.foliopro.api.repository;

import com.foliopro.api.model.IpoOrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IpoOrderRepository extends JpaRepository<IpoOrderEntity, Long> {
    List<IpoOrderEntity> findByUserIdAndMarketOrderBySortOrderAsc(Long userId, String market);

    /** Runs at once, so the new rows of the same IPOs can be inserted in the same transaction. */
    @Modifying
    @Query("delete from IpoOrderEntity entry where entry.userId = :userId and entry.market = :market")
    void deleteAllByUserIdAndMarket(@Param("userId") Long userId, @Param("market") String market);
}
