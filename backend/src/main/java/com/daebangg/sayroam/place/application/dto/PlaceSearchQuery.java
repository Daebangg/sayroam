package com.daebangg.sayroam.place.application.dto;

import com.daebangg.sayroam.place.domain.Coordinate;
import com.daebangg.sayroam.place.domain.PlaceKeyword;

/** 장소 검색 조건. center는 회원이 보고 있는 지도의 중심이다. */
public record PlaceSearchQuery(PlaceKeyword keyword, Coordinate center) {
}
