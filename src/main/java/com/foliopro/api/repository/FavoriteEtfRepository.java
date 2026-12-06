package com.foliopro.api.repository;

import com.foliopro.api.model.FavoriteEtfEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FavoriteEtfRepository extends JpaRepository<FavoriteEtfEntity, Long> {
    /** The ids of the user's favorite ETFs of one market, ascending. */
    @Query("select f.etfId from FavoriteEtfEntity f, EtfEntity e "
            + "where f.userId = :userId and e.id = f.etfId and e.market = :market order by f.etfId")
    List<Long> findEtfIdsByUserIdAndMarket(@Param("userId") Long userId, @Param("market") String market);

    boolean existsByUserIdAndEtfId(Long userId, Long etfId);

    void deleteByUserIdAndEtfId(Long userId, Long etfId);
}
