package com.daebangg.sayroam.place.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SearchConditionTest {
    private static final RegionPath SEOUL_PATH = new RegionPath(List.of("서울", "중구"));
    private static final RegionPath GYEONGJU_PATH = new RegionPath(List.of("경북", "경주시"));
    private static final Coordinate SEOUL_MAP = PlaceFixture.coordinate(37.5665, 126.9780);
    private static final Coordinate GYEONGJU_MAP = PlaceFixture.coordinate(35.79, 129.33);
    private static final Region GYEONGJU = new Region(List.of("경주", "경주시"), GYEONGJU_PATH,
            PlaceFixture.coordinate(35.84, 129.21), 9000);
    private static final RegionTable REGIONS = new RegionTable(List.of(GYEONGJU));
    private static final SearchKind CAFE = SearchKind.of("카페").orElseThrow();
    private static final String SEOUL_ADDRESS = "서울특별시 중구 세종대로 1";
    private static final String GYEONGJU_ADDRESS = "경상북도 경주시 불국로 1";

    @Test
    void 마지막_낱말의_종류를_가려낸다() {
        // when
        SearchCondition condition = inSeoul("황리단길", "카페");

        // then
        assertThat(condition.kind()).isEqualTo(CAFE);
        assertThat(condition.words()).containsExactly("황리단길");
    }

    @Test
    void 첫_낱말의_종류는_나머지가_모두_지역일_때만_가려낸다() {
        // when & then
        assertThat(inSeoul("카페", "경주").kind()).isEqualTo(CAFE);
        assertThat(inSeoul("카페", "노티드").kind()).isEqualTo(SearchKind.ANY);
        assertThat(inSeoul("카페", "노티드").words()).containsExactly("카페", "노티드");
    }

    @Test
    void 지역만_말하면_그_지역의_관광지를_찾는다() {
        // when
        SearchCondition condition = inSeoul("경주");

        // then
        assertThat(condition.wantsRegionSights()).isTrue();
        assertThat(condition.region()).isEqualTo(GYEONGJU);
        assertThat(inSeoul("경주", "관광지").wantsRegionSights()).isTrue();
        assertThat(inSeoul("경주", "불국사").wantsRegionSights()).isFalse();
        assertThat(inSeoul("관광지").wantsRegionSights()).isFalse();
    }

    @Test
    void 이름이_가리키는_자리로_옮기면_종류만_남는다() {
        // when
        SearchCondition moved = inSeoul("황리단길", "카페").aroundSpot(GYEONGJU_MAP);

        // then
        assertThat(moved.words()).isEmpty();
        assertThat(moved.kind()).isEqualTo(CAFE);
        assertThat(moved.center()).isEqualTo(GYEONGJU_MAP);
    }

    @Test
    void 지도가_말한_지역_밖이면_지역의_가운데에서_찾는다() {
        // when & then
        assertThat(inSeoul("경주", "맛집").center()).isEqualTo(GYEONGJU.center());
    }

    @Test
    void 지도가_이미_말한_지역이면_지도_중심에서_찾는다() {
        // when & then
        assertThat(SearchCondition.of(List.of("경주", "맛집"), REGIONS, GYEONGJU_MAP, GYEONGJU_PATH).center())
                .isEqualTo(GYEONGJU_MAP);
    }

    @Test
    void 찾을_것이_없으면_비어_있다() {
        // when & then
        assertThat(inSeoul().isEmpty()).isTrue();
        assertThat(inSeoul("카페").isEmpty()).isFalse();
    }

    @Test
    void 이름을_못_찾은_여러_낱말은_첫_낱말을_동네로_볼_수_있다() {
        // given
        NamedPlaces found = NamedPlaces.of(List.of(), List.of(seoulStore("홍대 샤브샤브")));

        // when & then
        assertThat(inSeoul("홍대", "샤브샤브").mayStartWithNeighborhood(NamedPlaces.NONE)).isTrue();
        assertThat(inSeoul("홍대", "샤브샤브").mayStartWithNeighborhood(found)).isFalse();
        assertThat(inSeoul("샤브샤브").mayStartWithNeighborhood(NamedPlaces.NONE)).isFalse();
    }

    @Test
    void 첫_낱말의_동네로_옮기면_첫_낱말만_뺀다() {
        // when
        SearchCondition moved = inSeoul("홍대", "샤브샤브").aroundFirstWord(GYEONGJU_MAP);

        // then
        assertThat(moved.words()).containsExactly("샤브샤브");
        assertThat(moved.center()).isEqualTo(GYEONGJU_MAP);
    }

    @Test
    void 가까이에_다섯_곳이_없으면_넓혀_찾는다() {
        // given
        Place cafe = seoulStore("숲카페");

        // when & then
        assertThat(inSeoul("카페").needsWiderArea(Collections.nCopies(4, cafe), NamedPlaces.NONE)).isTrue();
        assertThat(inSeoul("카페").needsWiderArea(Collections.nCopies(5, cafe), NamedPlaces.NONE)).isFalse();
    }

    @Test
    void 종류_없이_이름으로_이미_찾았으면_넓히지_않는다() {
        // given
        NamedPlaces found = NamedPlaces.of(List.of(), List.of(seoulStore("불국사식당")));
        NamedPlaces common = NamedPlaces.of(List.of(),
                Collections.nCopies(NamedPlaces.MAX_STORES + 1, seoulStore("불국사식당")));

        // when & then
        assertThat(inSeoul("불국사").needsWiderArea(List.of(), found)).isFalse();
        assertThat(inSeoul("불국사", "카페").needsWiderArea(List.of(), found)).isTrue();
        assertThat(inSeoul("불국사").needsWiderArea(List.of(), common)).isTrue();
    }

    @Test
    void 멀어도_이름이_같은_관광지가_먼저_온다() {
        // given
        Place temple = PlaceFixture.tour("불국사", PlaceCategory.ATTRACTION, GYEONGJU_ADDRESS, 35.79, 129.33, 60);
        Place restaurant = PlaceFixture.store("불국사 가는 길 한식뷔페", PlaceCategory.RESTAURANT, SEOUL_ADDRESS,
                37.5700, 126.9800);

        // when & then
        assertThat(inSeoul("불국사").best(NamedPlaces.of(List.of(temple), List.of()), List.of(restaurant)))
                .containsExactly(temple, restaurant);
    }

    @Test
    void 같은_조건이면_가까운_곳이_먼저_온다() {
        // given
        Place far = PlaceFixture.store("스타벅스", PlaceCategory.RESTAURANT, SEOUL_ADDRESS, 37.59, 126.9780);
        Place near = PlaceFixture.store("스타벅스", PlaceCategory.RESTAURANT, SEOUL_ADDRESS, 37.57, 126.9780);

        // when & then
        assertThat(inSeoul("스타벅스").best(NamedPlaces.of(List.of(), List.of(far, near)), List.of()))
                .containsExactly(near, far);
    }

    @Test
    void 다른_지역은_뒤로_간다() {
        // given: 경주를 말했으므로 가운데에 더 가까운 포항보다 경주가 먼저다
        Place pohang = PlaceFixture.store("국밥", PlaceCategory.RESTAURANT, "경상북도 포항시 남구 1", 35.841, 129.211);
        Place gyeongju = PlaceFixture.store("국밥", PlaceCategory.RESTAURANT, GYEONGJU_ADDRESS, 35.86, 129.23);

        // when & then
        assertThat(inSeoul("경주", "맛집").best(NamedPlaces.NONE, List.of(pohang, gyeongju)))
                .containsExactly(gyeongju, pohang);
    }

    @Test
    void 이름으로_찾은_곳은_말한_종류만_남긴다() {
        // given
        Place cafe = seoulStore("황리단길 카페");
        Place noodle = seoulStore("황리단길 국수");

        // when & then
        assertThat(inSeoul("황리단길", "카페").best(NamedPlaces.of(List.of(), List.of(cafe, noodle)), List.of()))
                .containsExactly(cafe);
    }

    @Test
    void 두_번_찾은_같은_장소는_한_번만_준다() {
        // given: 메모리와 DB에서 온 같은 장소는 id만 같고 다른 객체다
        Place temple = PlaceFixture.tour("불국사", PlaceCategory.ATTRACTION, GYEONGJU_ADDRESS, 35.79, 129.33);
        Place same = PlaceFixture.withId(temple.getId(), "불국사", GYEONGJU_ADDRESS, 35.79, 129.33);

        // when & then
        assertThat(inSeoul("불국사").best(NamedPlaces.of(List.of(temple), List.of()), List.of(same))).hasSize(1);
    }

    @Test
    void 최대_다섯_곳을_고르고_점수가_같으면_먼저_저장한_곳이_앞선다() {
        // given
        List<Place> places = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            places.add(seoulStore("숲카페"));
        }

        // when & then
        assertThat(inSeoul("카페").best(NamedPlaces.NONE, places.reversed())).isEqualTo(places.subList(0, 5));
    }

    private SearchCondition inSeoul(String... words) {
        return SearchCondition.of(List.of(words), REGIONS, SEOUL_MAP, SEOUL_PATH);
    }

    private Place seoulStore(String name) {
        return PlaceFixture.store(name, PlaceCategory.RESTAURANT, SEOUL_ADDRESS, 37.57, 126.98);
    }
}
