package com.daebangg.sayroam.place.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class CoordinateTest {

    @Test
    void 적도에서는_경도와_위도_1도의_거리가_같다() {
        // when & then
        assertThat(coordinate("0").longitudeScale()).isEqualTo(1.0);
    }

    @Test
    void 위도가_높을수록_경도_1도의_거리가_짧아진다() {
        // when & then
        assertThat(coordinate("60").longitudeScale()).isCloseTo(0.5, within(0.0001));
        assertThat(coordinate("-60").longitudeScale()).isCloseTo(0.5, within(0.0001));
    }

    @Test
    void 극점에서도_0이_되지_않는다() {
        // when & then
        assertThat(coordinate("90").longitudeScale()).isPositive();
    }

    @Test
    void 두_좌표_사이의_거리를_km로_준다() {
        // given
        Coordinate seoulCityHall = new Coordinate(new BigDecimal("37.5663"), new BigDecimal("126.9779"));
        Coordinate bulguksa = new Coordinate(new BigDecimal("35.7900"), new BigDecimal("129.3320"));

        // when & then
        assertThat(seoulCityHall.distanceKmTo(bulguksa)).isCloseTo(287, within(3.0));
        assertThat(seoulCityHall.distanceKmTo(seoulCityHall)).isZero();
    }

    private Coordinate coordinate(String latitude) {
        return new Coordinate(new BigDecimal(latitude), BigDecimal.ZERO);
    }
}
