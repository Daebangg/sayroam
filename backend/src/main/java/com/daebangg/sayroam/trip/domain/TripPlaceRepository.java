package com.daebangg.sayroam.trip.domain;

import java.util.List;

public interface TripPlaceRepository {
    <S extends TripPlace> S save(S tripPlace);

    List<TripPlace> findAllByTripIdForUpdate(Long tripId);

    void delete(TripPlace tripPlace);
}
