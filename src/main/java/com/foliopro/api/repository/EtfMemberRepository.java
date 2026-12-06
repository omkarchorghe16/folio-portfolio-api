package com.foliopro.api.repository;

import com.foliopro.api.model.EtfMemberEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EtfMemberRepository extends JpaRepository<EtfMemberEntity, Long> {
    List<EtfMemberEntity> findByCategoryIdOrderBySortOrderAsc(Long categoryId);

    List<EtfMemberEntity> findByCategoryIdInOrderBySortOrderAsc(Collection<Long> categoryIds);

    Optional<EtfMemberEntity> findByCategoryIdAndEtfId(Long categoryId, Long etfId);

    long countByCategoryId(Long categoryId);

    long countByEtfId(Long etfId);

    @Query("select coalesce(max(m.sortOrder), 0) from EtfMemberEntity m where m.categoryId = :categoryId")
    int findMaxSortOrder(@Param("categoryId") Long categoryId);
}
