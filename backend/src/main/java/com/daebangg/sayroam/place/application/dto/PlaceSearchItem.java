package com.daebangg.sayroam.place.application.dto;

import com.daebangg.sayroam.place.domain.PlaceCategory;
import com.daebangg.sayroam.place.domain.Store;

import java.math.BigDecimal;

/** 화면에 보여주는 장소·가게 검색 항목. TourAPI 장소는 address가 없을 수 있다. */
public record PlaceSearchItem(
        String sourceId,
        String name,
        PlaceCategory category,
        String address,
        BigDecimal latitude,
        BigDecimal longitude
) {
    public static PlaceSearchItem from(Store store) {
        return new PlaceSearchItem(store.getId(), store.getName().value(), store.getCategory(), store.getAddress(),
                store.getCoordinate().latitude(), store.getCoordinate().longitude());
    }
}
