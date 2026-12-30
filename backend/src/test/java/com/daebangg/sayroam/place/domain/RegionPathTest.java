package com.daebangg.sayroam.place.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RegionPathTest {

    @ParameterizedTest
    @CsvSource({
            "경기도 수원시 장안구 정조로 1, 경기 수원시 장안구",
            "서울특별시 중구 세종대로 1, 서울 중구",
            "강원특별자치도 강릉시 주문진읍 해안로 1, 강원 강릉시 주문진읍",
            "경상북도 경주시 불국로 385, 경북 경주시",
            "전남광주통합특별시 동구 금남로 1, 광주 동구",
            "전남광주통합특별시 여수시 돌산읍 1, 전남 여수시 돌산읍"
    })
    void 주소에서_시도부터_구와_읍까지_읽는다(String address, String expected) {
        // when & then
        assertThat(RegionPath.from(address)).isEqualTo(path(expected));
    }

    @ParameterizedTest
    @CsvSource({
            "세종특별자치시 조치원읍 새내로 1, 세종 세종특별자치시 조치원읍",
            "세종특별자치시 세종특별자치시 조치원읍 새내로 1, 세종 세종특별자치시 조치원읍"
    })
    void 세종은_시를_한_번만_쓴_주소도_같은_지역으로_읽는다(String address, String expected) {
        // when & then
        assertThat(RegionPath.from(address)).isEqualTo(path(expected));
    }

    @ParameterizedTest
    @NullAndEmptySource
    void 주소가_없으면_어느_지역에도_속하지_않는다(String address) {
        // given
        RegionPath unknown = RegionPath.from(address);

        // when & then
        assertThat(unknown.isInside(path("경북"))).isFalse();
        assertThat(unknown.isSameProvince(path("경북"))).isFalse();
    }

    @Test
    void 더_넓은_지역_안에_있는지_안다() {
        // given
        RegionPath jangan = path("경기 수원시 장안구");

        // when & then
        assertThat(jangan.isInside(path("경기"))).isTrue();
        assertThat(jangan.isInside(path("경기 수원시"))).isTrue();
        assertThat(jangan.isInside(jangan)).isTrue();
        assertThat(jangan.isInside(path("경기 용인시"))).isFalse();
        assertThat(path("경기").isInside(jangan)).isFalse();
    }

    @Test
    void 같은_시도인지_안다() {
        // when & then
        assertThat(path("경기 수원시").isSameProvince(path("경기 용인시"))).isTrue();
        assertThat(path("경기 광주시").isSameProvince(path("광주 동구"))).isFalse();
    }

    private RegionPath path(String levels) {
        return new RegionPath(List.of(levels.split(" ")));
    }
}
