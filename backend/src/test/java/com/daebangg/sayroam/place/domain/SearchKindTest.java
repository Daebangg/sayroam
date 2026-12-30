package com.daebangg.sayroam.place.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SearchKindTest {
    private static final String ADDRESS = "서울특별시 마포구 어울마당로 1";

    @Test
    void 맛집은_모든_음식점이다() {
        // given
        SearchKind kind = SearchKind.of("맛집").orElseThrow();

        // when & then
        assertThat(kind.matches(store("홍대 국밥", PlaceCategory.RESTAURANT))).isTrue();
        assertThat(kind.matches(store("홍대 호텔", PlaceCategory.LODGING))).isFalse();
    }

    @Test
    void 카페는_이름에_카페가_있는_음식점이다() {
        // given
        SearchKind kind = SearchKind.of("카페").orElseThrow();

        // when & then
        assertThat(kind.matches(store("숲속카페", PlaceCategory.RESTAURANT))).isTrue();
        assertThat(kind.matches(store("홍대 국밥", PlaceCategory.RESTAURANT))).isFalse();
    }

    @Test
    void 캠핑장은_숙박과_레포츠를_모두_찾는다() {
        // given
        SearchKind kind = SearchKind.of("캠핑장").orElseThrow();

        // when & then
        assertThat(kind.matches(store("난지캠핑장", PlaceCategory.LODGING))).isTrue();
        assertThat(kind.matches(store("노을캠핑장", PlaceCategory.ACTIVITY))).isTrue();
        assertThat(kind.matches(store("캠핑용품점", PlaceCategory.SHOPPING))).isFalse();
    }

    @Test
    void 종류를_말하지_않으면_모든_장소가_맞다() {
        // when & then
        assertThat(SearchKind.ANY.matches(store("홍대 호텔", PlaceCategory.LODGING))).isTrue();
    }

    @Test
    void 종류가_아닌_낱말은_없음을_준다() {
        // when & then
        assertThat(SearchKind.of("불국사")).isEmpty();
    }

    @Test
    void 붙어_있는_종류는_가장_긴_낱말로_찾는다() {
        // when & then
        assertThat(SearchKind.suffixOf("홍대게스트하우스")).contains("게스트하우스");
        assertThat(SearchKind.suffixOf("전주막국수")).contains("막국수");
        assertThat(SearchKind.suffixOf("불국사")).isEmpty();
    }

    private Place store(String name, PlaceCategory category) {
        return PlaceFixture.store(name, category, ADDRESS, 37.55, 126.92);
    }
}
