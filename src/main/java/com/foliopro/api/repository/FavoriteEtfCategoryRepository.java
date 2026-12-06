package com.foliopro.api.repository;

import com.foliopro.api.model.FavoriteEtfCategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FavoriteEtfCategoryRepository extends JpaRepository<FavoriteEtfCategoryEntity, Long> {
    /** The ids of the user's favorite groups of one market. */
    @Query("select f.categoryId from FavoriteEtfCategoryEntity f, EtfCategoryEntity c "
            + "where f.userId = :userId and c.id = f.categoryId and c.market = :market")
    List<Long> findCategoryIdsByUserIdAndMarket(@Param("userId") Long userId, @Param("market") String market);

    boolean existsByUserIdAndCategoryId(Long userId, Long categoryId);

    void deleteByUserIdAndCategoryId(Long userId, Long categoryId);
}
