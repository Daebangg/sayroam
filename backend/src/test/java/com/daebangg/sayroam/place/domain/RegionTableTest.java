package com.daebangg.sayroam.place.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RegionTableTest {
    private static final Region GYEONGJU = region("경주,경주시", "경북 경주시", 9000);
    private static final Region GOYANG = region("고양,고양시", "경기 고양시", 20000);
    private static final Region GWANGJU_CITY = region("광주,광주광역시", "광주", 30000);
    private static final Region GYEONGGI = region("경기,경기도", "경기", 200000);
    private static final Region GYEONGGI_GWANGJU = region("광주,광주시", "경기 광주시", 8000);
    private static final Region GANGWON_GOSEONG = region("고성,고성군", "강원 고성군", 900);
    private static final Region GYEONGNAM_GOSEONG = region("고성,고성군", "경남 고성군", 700);
    private static final Region JEJU = region("제주,제주도", "제주", 50000);
    private static final Region JEJU_CITY = region("제주,제주시", "제주 제주시", 35000);
    private static final RegionPath SEOUL_MAP = path("서울 중구");

    private final RegionTable regionTable = new RegionTable(List.of(GYEONGJU, GOYANG, GWANGJU_CITY, GYEONGGI,
            GYEONGGI_GWANGJU, GANGWON_GOSEONG, GYEONGNAM_GOSEONG, JEJU, JEJU_CITY));

    @Test
    void 낱말에_있는_지역을_찾는다() {
        // when & then
        assertThat(regionTable.find(List.of("경주", "불국사"), SEOUL_MAP)).contains(GYEONGJU);
        assertThat(regionTable.find(List.of("불국사"), SEOUL_MAP)).isEmpty();
    }

    @Test
    void 이름이_겹치면_지도가_있는_시도를_고른다() {
        // when & then
        assertThat(regionTable.find(List.of("고성"), path("경남 통영시"))).contains(GYEONGNAM_GOSEONG);
    }

    @Test
    void 이름이_겹치고_지도가_다른_시도에_있으면_장소가_많은_곳을_고른다() {
        // when & then
        assertThat(regionTable.find(List.of("고성"), SEOUL_MAP)).contains(GANGWON_GOSEONG);
    }

    @Test
    void 지역을_겹쳐_말하면_모두_맞는_곳을_고른다() {
        // when & then
        assertThat(regionTable.find(List.of("경기", "광주"), path("광주 동구"))).contains(GYEONGGI_GWANGJU);
    }

    @Test
    void 서로_다른_지역을_말하면_어느_곳도_고르지_않는다() {
        // when & then
        assertThat(regionTable.find(List.of("경주", "제주"), SEOUL_MAP)).isEmpty();
    }

    @Test
    void 붙여_쓴_말에서_지역_이름을_뗀다() {
        // when & then
        assertThat(regionTable.split("경주불국사")).containsExactly("경주", "불국사");
        assertThat(regionTable.split("버거킹고양점")).containsExactly("버거킹", "고양");
    }

    @Test
    void 가장_긴_지역_이름을_뗀다() {
        // when & then
        assertThat(regionTable.split("경주시청사")).containsExactly("경주시", "청사");
    }

    @Test
    void 떼고_한_글자만_남으면_나누지_않는다() {
        // when & then
        assertThat(regionTable.split("경주빵")).containsExactly("경주빵");
        assertThat(regionTable.split("불국사")).containsExactly("불국사");
    }

    private static Region region(String names, String levels, int placeCount) {
        return new Region(List.of(names.split(",")), path(levels), PlaceFixture.coordinate(36, 128), placeCount);
    }

    private static RegionPath path(String levels) {
        return new RegionPath(List.of(levels.split(" ")));
    }
}
