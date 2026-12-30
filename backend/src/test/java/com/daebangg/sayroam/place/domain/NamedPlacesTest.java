package com.daebangg.sayroam.place.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class NamedPlacesTest {
    private static final Region GYEONGJU = new Region(List.of("경주"), new RegionPath(List.of("경북", "경주시")),
            PlaceFixture.coordinate(35.84, 129.21), 9000);

    @Test
    void 이름이_한곳에_몰리면_그_자리를_준다() {
        // given
        NamedPlaces named = NamedPlaces.of(List.of(), List.of(
                store("황리단길 카페", 35.8360, 129.2100),
                store("황리단길 분식", 35.8380, 129.2110),
                store("황리단길 서울점", 37.5000, 127.0000)));

        // when
        Coordinate spot = named.gatheringSpot(null).orElseThrow();

        // then
        assertThat(spot.latitude().doubleValue()).isCloseTo(35.8370, within(0.0001));
        assertThat(spot.longitude().doubleValue()).isCloseTo(129.2105, within(0.0001));
    }

    @Test
    void 이름이_전국에_흩어져_있으면_자리를_주지_않는다() {
        // given: 가장 많이 모인 곳도 전체의 8분의 1이 안 된다
        List<Place> scattered = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            scattered.add(store("스타벅스 " + i, 35 + i * 0.2, 127));
        }

        // when & then
        assertThat(NamedPlaces.of(List.of(), scattered).gatheringSpot(null)).isEmpty();
    }

    @Test
    void 지역을_말하면_그_지역_안에서_몰린_자리를_준다() {
        // given
        NamedPlaces named = NamedPlaces.of(List.of(), List.of(
                store("중앙시장 1", 37.5000, 127.0000),
                store("중앙시장 2", 37.5000, 127.0000),
                inGyeongju("중앙시장 3", 35.8400, 129.2100)));

        // when & then
        assertThat(named.gatheringSpot(GYEONGJU).orElseThrow().latitude().doubleValue()).isCloseTo(35.84, within(0.0001));
    }

    @Test
    void 다섯_곳이_몰려_있어야_동네_이름으로_본다() {
        // given
        Place place = store("홍대", 37.55, 126.92);

        // when & then
        assertThat(NamedPlaces.of(List.of(), Collections.nCopies(5, place)).isNeighborhoodName()).isTrue();
        assertThat(NamedPlaces.of(List.of(), Collections.nCopies(4, place)).isNeighborhoodName()).isFalse();
    }

    @Test
    void 가게가_너무_많으면_흔한_말로_보고_장소를_비운다() {
        // given
        Place store = store("카페", 37.55, 126.92);
        Place tour = PlaceFixture.tour("카페거리", PlaceCategory.ATTRACTION, null, 37.55, 126.92);

        // when
        NamedPlaces common = NamedPlaces.of(List.of(tour), Collections.nCopies(NamedPlaces.MAX_STORES + 1, store));

        // then
        assertThat(common.places()).isEmpty();
        assertThat(common.isNone()).isFalse();
        assertThat(common.gatheringSpot(null)).isEmpty();
    }

    @Test
    void 관광공사_장소와_가게를_합친다() {
        // given
        Place store = store("불국사식당", 35.79, 129.33);
        Place tour = PlaceFixture.tour("불국사", PlaceCategory.ATTRACTION, null, 35.79, 129.33);

        // when & then
        assertThat(NamedPlaces.of(List.of(tour), List.of(store)).places()).containsExactly(tour, store);
        assertThat(NamedPlaces.of(List.of(), List.of()).isNone()).isTrue();
    }

    private Place store(String name, double latitude, double longitude) {
        return PlaceFixture.store(name, PlaceCategory.RESTAURANT, "서울특별시 중구 1", latitude, longitude);
    }

    private Place inGyeongju(String name, double latitude, double longitude) {
        return PlaceFixture.store(name, PlaceCategory.RESTAURANT, "경상북도 경주시 1", latitude, longitude);
    }
}
