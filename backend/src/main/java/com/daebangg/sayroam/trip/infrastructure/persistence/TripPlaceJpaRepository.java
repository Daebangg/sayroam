package com.daebangg.sayroam.trip.infrastructure.persistence;

import com.daebangg.sayroam.trip.domain.TripPlace;
import com.daebangg.sayroam.trip.domain.TripPlaceRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TripPlaceJpaRepository extends TripPlaceRepository, JpaRepository<TripPlace, Long> {
    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select tp from TripPlace tp where tp.trip.id = :tripId")
    List<TripPlace> findAllByTripIdForUpdate(@Param("tripId") Long tripId);
}
