package com.daebangg.sayroam.place.domain;

import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

/** 저장된 장소처럼 id와 유명도를 가진 장소를 만든다. 둘 다 DB에서만 채워지는 값이라 직접 넣는다. */
final class PlaceFixture {
    private static final String SOURCE_CATEGORY_CODE = "12";
    private static long sequence;

    private PlaceFixture() {
    }

    static Place tour(String name, PlaceCategory category, String address, double latitude, double longitude) {
        return tour(name, category, address, latitude, longitude, 0);
    }

    static Place tour(String name, PlaceCategory category, String address, double latitude, double longitude,
                      int popularity) {
        Place place = Place.tour("T" + sequence, new PlaceName(name), category, SOURCE_CATEGORY_CODE, address,
                coordinate(latitude, longitude));
        ReflectionTestUtils.setField(place, "popularity", popularity);
        return saved(place);
    }

    static Place store(String name, PlaceCategory category, String address, double latitude, double longitude) {
        return saved(Place.store("S" + sequence, new PlaceName(name), category, SOURCE_CATEGORY_CODE, address,
                coordinate(latitude, longitude)));
    }

    static Place withId(Long id, String name, String address, double latitude, double longitude) {
        Place place = tour(name, PlaceCategory.ATTRACTION, address, latitude, longitude);
        ReflectionTestUtils.setField(place, "id", id);
        return place;
    }

    static Coordinate coordinate(double latitude, double longitude) {
        return new Coordinate(BigDecimal.valueOf(latitude), BigDecimal.valueOf(longitude));
    }

    private static Place saved(Place place) {
        ReflectionTestUtils.setField(place, "id", ++sequence);
        return place;
    }
}
