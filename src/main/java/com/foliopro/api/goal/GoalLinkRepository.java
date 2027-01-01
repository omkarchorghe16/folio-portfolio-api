package com.foliopro.api.goal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface GoalLinkRepository extends JpaRepository<GoalLinkEntity, Long> {
    List<GoalLinkEntity> findByUserIdOrderById(Long userId);

    /** At once, so that the same holding can be linked again in the same transaction. */
    @Modifying
    @Query("delete from GoalLinkEntity link where link.goalId = :goalId")
    void deleteAllOfGoal(Long goalId);
}
