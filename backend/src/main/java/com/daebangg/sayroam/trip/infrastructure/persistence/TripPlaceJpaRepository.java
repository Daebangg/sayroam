package com.daebangg.sayroam.trip.infrastructure.persistence;

import com.daebangg.sayroam.trip.domain.TripPlace;
import com.daebangg.sayroam.trip.domain.TripPlaceRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TripPlaceJpaRepository extends TripPlaceRepository, JpaRepository<TripPlace, Long> {
    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select tp
            from TripPlace tp
            where tp.id = :tripPlaceId
              and tp.trip.id in (select t.id
                                 from Trip t
                                 join RoomMember m on m.room.id = t.roomId
                                 where m.userId = :userId
                                   and m.status = com.daebangg.sayroam.room.domain.RoomMemberStatus.JOINED)
            """)
    Optional<TripPlace> findAccessibleForUpdate(@Param("userId") Long userId, @Param("tripPlaceId") Long tripPlaceId);
}
