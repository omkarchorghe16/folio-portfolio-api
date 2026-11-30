package com.foliopro.api.repository;

import com.foliopro.api.model.IndiaSectorOrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IndiaSectorOrderRepository extends JpaRepository<IndiaSectorOrderEntity, Long> {
    List<IndiaSectorOrderEntity> findByUserIdOrderBySortOrderAsc(Long userId);

    /** Runs at once, so the new rows of the same sectors can be inserted in the same transaction. */
    @Modifying
    @Query("delete from IndiaSectorOrderEntity entry where entry.userId = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);
}
