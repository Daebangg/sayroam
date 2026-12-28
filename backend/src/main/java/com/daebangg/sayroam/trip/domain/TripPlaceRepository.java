package com.daebangg.sayroam.trip.domain;

import java.util.Optional;

public interface TripPlaceRepository {
    <S extends TripPlace> S save(S tripPlace);

    Optional<TripPlace> findAccessibleForUpdate(Long userId, Long tripPlaceId);

    void delete(TripPlace tripPlace);
}
