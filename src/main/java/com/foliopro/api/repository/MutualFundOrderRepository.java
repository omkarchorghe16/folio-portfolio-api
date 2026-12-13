package com.foliopro.api.repository;

import com.foliopro.api.model.MutualFundOrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MutualFundOrderRepository extends JpaRepository<MutualFundOrderEntity, Long> {
    List<MutualFundOrderEntity> findByUserIdOrderByScopeAscSortOrderAsc(Long userId);

    /** Runs at once, so the new rows of the same items can be inserted in the same transaction. */
    @Modifying
    @Query("delete from MutualFundOrderEntity entry where entry.userId = :userId and entry.scope = :scope")
    void deleteAllByUserIdAndScope(@Param("userId") Long userId, @Param("scope") String scope);
}
