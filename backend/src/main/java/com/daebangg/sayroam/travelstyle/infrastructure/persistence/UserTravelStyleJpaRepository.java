package com.daebangg.sayroam.travelstyle.infrastructure.persistence;

import com.daebangg.sayroam.travelstyle.domain.UserTravelStyle;
import com.daebangg.sayroam.travelstyle.domain.UserTravelStyleRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserTravelStyleJpaRepository extends UserTravelStyleRepository, JpaRepository<UserTravelStyle, Long> {
    @Override
    @Modifying
    @Query("delete from UserTravelStyle e where e.userId = :userId")
    void deleteByUserId(@Param("userId") long userId);

    @Override
    @EntityGraph(attributePaths = "item")
    List<UserTravelStyle> findByUserId(long userId);
}
