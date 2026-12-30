package com.daebangg.sayroam.place.application.dto;

import com.daebangg.sayroam.place.domain.Place;
import com.daebangg.sayroam.place.domain.PlaceCategory;
import com.daebangg.sayroam.place.domain.PlaceSource;

import java.math.BigDecimal;

/** 화면에 보여주는 장소 검색 항목. address와 thumbnailUrl은 출처에 없으면 null이다. */
public record PlaceSearchItem(
        PlaceSource source,
        String sourceId,
        String name,
        PlaceCategory category,
        String address,
        BigDecimal latitude,
        BigDecimal longitude,
        String thumbnailUrl
) {
    public static PlaceSearchItem from(Place place) {
        return new PlaceSearchItem(place.getSource(), place.getSourceId(), place.getName().value(),
                place.getCategory(), place.getAddress(), place.getCoordinate().latitude(),
                place.getCoordinate().longitude(), place.getThumbnailUrl());
    }
}
