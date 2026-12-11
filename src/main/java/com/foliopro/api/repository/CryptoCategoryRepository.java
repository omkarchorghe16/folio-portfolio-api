package com.foliopro.api.repository;

import com.foliopro.api.model.CryptoCategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CryptoCategoryRepository extends JpaRepository<CryptoCategoryEntity, Long> {
    List<CryptoCategoryEntity> findByUserIdOrderBySortOrderAscNameAsc(Long userId);

    Optional<CryptoCategoryEntity> findByIdAndUserId(Long id, Long userId);

    @Query("select coalesce(max(c.sortOrder), 0) from CryptoCategoryEntity c where c.userId = :userId")
    int findMaxSortOrder(@Param("userId") Long userId);
}
