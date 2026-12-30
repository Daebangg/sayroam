package com.daebangg.sayroam.place.domain;

import java.util.List;

/** 지역 하나. names는 회원이 부르는 이름(경주, 경주시), center는 장소가 모인 곳의 가운데다. */
public record Region(List<String> names, RegionPath path, Coordinate center, int placeCount) {
    public Region {
        names = List.copyOf(names);
    }

    boolean isCalled(String word) {
        return names.contains(word);
    }

    boolean contains(Place place) {
        return contains(RegionPath.from(place.getAddress()));
    }

    boolean contains(RegionPath other) {
        return other.isInside(path);
    }
}
