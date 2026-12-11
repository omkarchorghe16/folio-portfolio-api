package com.foliopro.api.repository;

import com.foliopro.api.model.CryptoMemberEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CryptoMemberRepository extends JpaRepository<CryptoMemberEntity, Long> {
    List<CryptoMemberEntity> findByCategoryIdOrderBySortOrderAsc(Long categoryId);

    List<CryptoMemberEntity> findByCategoryIdInOrderBySortOrderAsc(Collection<Long> categoryIds);

    Optional<CryptoMemberEntity> findByCategoryIdAndCoinId(Long categoryId, Long coinId);

    @Query("select coalesce(max(m.sortOrder), 0) from CryptoMemberEntity m where m.categoryId = :categoryId")
    int findMaxSortOrder(@Param("categoryId") Long categoryId);
}
