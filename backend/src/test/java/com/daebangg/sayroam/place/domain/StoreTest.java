package com.daebangg.sayroam.place.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class StoreTest {
    private static final String ID = "MA0101202510A0009370";
    private static final PlaceName NAME = new PlaceName("비움안국");
    private static final String INDUSTRY_CODE = "I20401";
    private static final String ADDRESS = "서울특별시 종로구 북촌로4길 8";
    private static final Coordinate COORDINATE = new Coordinate(new BigDecimal("37.5789"), new BigDecimal("126.9861"));

    @Test
    void 가게를_장소로_바꾼다() {
        // given
        Store store = new Store(ID, NAME, PlaceCategory.RESTAURANT, INDUSTRY_CODE, ADDRESS, COORDINATE);

        // when
        Place place = store.toPlace();

        // then
        assertThat(place).usingRecursiveComparison()
                .isEqualTo(Place.store(ID, NAME, PlaceCategory.RESTAURANT, INDUSTRY_CODE, ADDRESS, COORDINATE));

    }

}