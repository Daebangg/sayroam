package com.daebangg.sayroam.place.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TourPlacesTest {
    private static final Region GYEONGJU = new Region(List.of("경주"), new RegionPath(List.of("경북", "경주시")),
            PlaceFixture.coordinate(35.84, 129.21), 9000);

    private final Place bulguksa = tour("경주 불국사", PlaceCategory.ATTRACTION, "경상북도 경주시 1", 35.79, 129.33, 60);
    private final Place museum = tour("국립경주박물관", PlaceCategory.CULTURE, "경상북도 경주시 2", 35.83, 129.23, 20);
    private final Place unknownSight = tour("경주 마을", PlaceCategory.ATTRACTION, "경상북도 경주시 3", 35.84, 129.21, 0);
    private final Place hotel = tour("경주 호텔", PlaceCategory.LODGING, "경상북도 경주시 4", 35.84, 129.28, 99);
    private final Place palace = tour("경복궁", PlaceCategory.ATTRACTION, "서울특별시 종로구 1", 37.58, 126.98, 90);
    private final TourPlaces tourPlaces = new TourPlaces();

    @BeforeEach
    void setUp() {
        tourPlaces.replaceAll(List.of(unknownSight, bulguksa, museum, hotel, palace));
    }

    @Test
    void 이름_가운데에_있는_말로도_찾는다() {
        // when & then
        assertThat(tourPlaces.findNamed(List.of("불국사"))).containsExactly(bulguksa);
        assertThat(tourPlaces.findNamed(List.of("경주불국사"))).containsExactly(bulguksa);
    }

    @Test
    void 모든_낱말이_있는_곳만_찾는다() {
        // when & then
        assertThat(tourPlaces.findNamed(List.of("경주", "박물관"))).containsExactly(museum);
        assertThat(tourPlaces.findNamed(List.of("서울", "박물관"))).isEmpty();
    }

    @Test
    void 지도가_있는_지역은_가장_가까운_장소의_지역이다() {
        // when & then
        assertThat(tourPlaces.regionPathAt(PlaceFixture.coordinate(35.80, 129.30)))
                .isEqualTo(new RegionPath(List.of("경북", "경주시")));
    }

    @Test
    void 주소가_없는_장소는_건너뛰고_지역을_안다() {
        // given
        Place noAddress = tour("이름 없는 탑", PlaceCategory.ATTRACTION, null, 35.80, 129.30, 0);
        tourPlaces.replaceAll(List.of(noAddress, bulguksa, palace));

        // when & then
        assertThat(tourPlaces.regionPathAt(PlaceFixture.coordinate(35.80, 129.30)))
                .isEqualTo(new RegionPath(List.of("경북", "경주시")));
    }

    @Test
    void 장소가_하나도_없으면_지도가_있는_지역을_모른다() {
        // when & then
        assertThat(new TourPlaces().regionPathAt(PlaceFixture.coordinate(35.80, 129.30)))
                .isEqualTo(new RegionPath(List.of()));
    }

    @Test
    void 지역의_관광지를_유명한_순으로_준다() {
        // when & then
        assertThat(tourPlaces.findFamousSights(GYEONGJU, 5)).containsExactly(bulguksa, museum, unknownSight);
        assertThat(tourPlaces.findFamousSights(GYEONGJU, 1)).containsExactly(bulguksa);
    }

    private static Place tour(String name, PlaceCategory category, String address, double latitude, double longitude,
                              int popularity) {
        return PlaceFixture.tour(name, category, address, latitude, longitude, popularity);
    }
}
