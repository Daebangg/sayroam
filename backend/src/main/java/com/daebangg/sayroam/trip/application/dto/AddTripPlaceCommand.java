package com.daebangg.sayroam.trip.application.dto;

import com.daebangg.sayroam.place.domain.PlaceSource;

public record AddTripPlaceCommand(PlaceSource source, String sourceId, Integer day, String memo) {
}
