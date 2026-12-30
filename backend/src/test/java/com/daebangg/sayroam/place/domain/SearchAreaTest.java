package com.daebangg.sayroam.place.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class SearchAreaTest {
    private static final double ONE_DEGREE_KM = 111.32;

    @Test
    void 중심에서_반경만큼_떨어진_위도_범위를_계산한다() {
        // given
        SearchArea area = area("37", "127", ONE_DEGREE_KM);

        // when & then
        assertThat(area.radiusDegrees()).isCloseTo(1.0, within(0.0001));
        assertThat(area.minLatitude()).isCloseTo(36.0, within(0.0001));
        assertThat(area.maxLatitude()).isCloseTo(38.0, within(0.0001));
    }

    @Test
    void 위도가_높으면_같은_거리라도_경도_범위를_넓힌다() {
        // given
        SearchArea area = area("60", "127", ONE_DEGREE_KM);

        // when & then
        assertThat(area.minLongitude()).isCloseTo(125.0, within(0.0001));
        assertThat(area.maxLongitude()).isCloseTo(129.0, within(0.0001));
    }

    @Test
    void 가까운_범위는_3km이고_넓은_범위는_20km다() {
        // given
        Coordinate center = PlaceFixture.coordinate(37, 127);

        // when & then
        assertThat(SearchArea.near(center)).isEqualTo(new SearchArea(center, 3));
        assertThat(SearchArea.wide(center)).isEqualTo(new SearchArea(center, 20));
    }

    private SearchArea area(String latitude, String longitude, double radiusKm) {
        return new SearchArea(new Coordinate(new BigDecimal(latitude), new BigDecimal(longitude)), radiusKm);
    }
}
