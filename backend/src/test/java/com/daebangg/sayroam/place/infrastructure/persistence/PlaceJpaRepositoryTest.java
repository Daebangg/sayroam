package com.daebangg.sayroam.place.infrastructure.persistence;

import com.daebangg.sayroam.place.PlaceRows;
import com.daebangg.sayroam.place.domain.Coordinate;
import com.daebangg.sayroam.place.domain.Place;
import com.daebangg.sayroam.place.domain.PlaceCategory;
import com.daebangg.sayroam.place.domain.SearchArea;
import com.daebangg.sayroam.place.domain.SearchKind;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
class PlaceJpaRepositoryTest extends DatabaseIntegrationTest {
    private static final double LATITUDE = 37.5;
    private static final double LONGITUDE = 127.0;
    private static final Coordinate CENTER = new Coordinate(BigDecimal.valueOf(LATITUDE), BigDecimal.valueOf(LONGITUDE));
    private static final SearchArea AREA = SearchArea.near(CENTER);

    @Autowired
    PlaceJpaRepository placeJpaRepository;

    @Autowired
    JdbcTemplate jdbc;

    PlaceRows rows;

    @BeforeEach
    void setUp() {
        rows = new PlaceRows(jdbc);
    }

    @Test
    void 이름이_첫_낱말로_시작하고_나머지_낱말이_있는_가게를_찾는다() {
        // given
        String matched = store("스타벅스 해운대점", 0.01);
        store("스타벅스 강남점", 0.01);
        store("해운대 스타벅스", 0.01);

        // when & then
        assertThat(findNamed("스타벅스", "해운대")).containsExactly(matched);
    }

    @Test
    void 첫_낱말이_한_글자면_가게는_이름으로_찾지_않는다() {
        // given
        store("더 카페", 0.01);

        // when & then
        assertThat(findNamed("더", "카페")).isEmpty();
    }

    @Test
    void 숨긴_가게는_이름으로_찾지_않는다() {
        // given
        rows.hidden("STORE", "스타벅스", LATITUDE, LONGITUDE);

        // when & then
        assertThat(findNamed("스타벅스")).isEmpty();
    }

    @Test
    void 범위_안에서_낱말이_모두_있는_장소를_가까운_순으로_찾는다() {
        // given
        String second = rows.storeWithText("신나족발", "신나족발 동작구 족발/보쌈", LATITUDE + 0.02, LONGITUDE);
        String first = rows.storeWithText("왕족발", "왕족발 동작구 족발/보쌈", LATITUDE + 0.01, LONGITUDE);
        rows.storeWithText("신나분식", "신나분식 동작구 분식", LATITUDE, LONGITUDE);
        rows.storeWithText("먼족발", "먼족발 동작구 족발/보쌈", LATITUDE + 0.05, LONGITUDE);

        // when & then
        assertThat(findNearby(List.of("동작구", "족발"), SearchKind.ANY)).containsExactly(first, second);
    }

    @Test
    void 말한_종류의_분류와_업종만_찾는다() {
        // given
        String cafe = rows.storeWithText("숲", "숲 역삼동 카페", LATITUDE, LONGITUDE);
        rows.storeWithText("숲국밥", "숲국밥 역삼동 국밥", LATITUDE, LONGITUDE);
        rows.store("카페 호텔", PlaceCategory.LODGING, null, LATITUDE, LONGITUDE);

        // when & then
        assertThat(findNearby(List.of(), SearchKind.of("카페").orElseThrow())).containsExactly(cafe);
    }

    @Test
    void 숨긴_장소는_근처에서_찾지_않는다() {
        // given
        rows.hidden("TOUR", "송정해수욕장", LATITUDE, LONGITUDE);

        // when & then
        assertThat(findNearby(List.of("송정해수욕장"), SearchKind.ANY)).isEmpty();
    }

    private String store(String name, double degreesNorth) {
        return rows.store(name, PlaceCategory.RESTAURANT, null, LATITUDE + degreesNorth, LONGITUDE);
    }

    private List<String> findNamed(String... words) {
        return sourceIds(placeJpaRepository.findNamed(List.of(words)).places());
    }

    private List<String> findNearby(List<String> words, SearchKind kind) {
        return sourceIds(placeJpaRepository.findNearby(words, kind, AREA));
    }

    private List<String> sourceIds(List<Place> places) {
        return places.stream().map(Place::getSourceId).toList();
    }
}
