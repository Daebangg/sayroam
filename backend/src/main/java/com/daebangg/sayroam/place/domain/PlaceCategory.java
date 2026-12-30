package com.daebangg.sayroam.place.domain;

/** 출처와 무관한 서비스 공통 장소 분류. */
public enum PlaceCategory {
    ATTRACTION(true),
    CULTURE(true),
    ACTIVITY(true),
    LODGING(false),
    SHOPPING(true),
    RESTAURANT(false);

    // 그 자체를 보러 가는 곳인지. 음식점·숙박은 여행 중에 들르는 곳으로 본다.
    private final boolean tourSpot;

    PlaceCategory(boolean tourSpot) {
        this.tourSpot = tourSpot;
    }

    boolean isTourSpot() {
        return tourSpot;
    }
}
