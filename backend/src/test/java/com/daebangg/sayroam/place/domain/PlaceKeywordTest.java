package com.daebangg.sayroam.place.domain;

import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.text.Normalizer;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlaceKeywordTest {
    private static final RegionTable REGIONS = new RegionTable(List.of(new Region(List.of("경주", "경주시"),
            new RegionPath(List.of("경북", "경주시")), PlaceFixture.coordinate(35.84, 129.21), 9000)));

    @Test
    void 공백으로_나눈_단어를_순서대로_준다() {
        // given
        PlaceKeyword keyword = new PlaceKeyword("강남  신나\t족발");

        // when & then
        assertThat(keyword.words()).containsExactly("강남", "신나", "족발");
    }

    @Test
    void 전각_공백으로도_단어를_나눈다() {
        // given
        PlaceKeyword keyword = new PlaceKeyword("강남\u3000카페\u00A0라떼");

        // when & then
        assertThat(keyword.words()).containsExactly("강남", "카페", "라떼");
    }

    @Test
    void 같은_단어는_한_번만_준다() {
        // given
        PlaceKeyword keyword = new PlaceKeyword("카페 강남 카페");

        // when & then
        assertThat(keyword.words()).containsExactly("카페", "강남");
    }

    @Test
    void 기호를_빼고_소문자_낱말로_나눈다() {
        // given
        PlaceKeyword keyword = new PlaceKeyword("N서울타워 (Cafe) #1호점!");

        // when & then
        assertThat(keyword.words()).containsExactly("n서울타워", "cafe", "1호점");
    }

    @Test
    void 자모가_풀린_한글도_같은_낱말로_본다() {
        // given: 맥에서 복사한 글자는 자음과 모음이 나뉘어 있다
        PlaceKeyword keyword = new PlaceKeyword(Normalizer.normalize("경주 맛집", Normalizer.Form.NFD));

        // when & then
        assertThat(keyword.words()).containsExactly("경주", "맛집");
    }

    @Test
    void 장소를_고르는_데_쓰이지_않는_말은_뺀다() {
        // given
        PlaceKeyword keyword = new PlaceKeyword("해운대 근처 카페 추천");

        // when & then
        assertThat(keyword.words()).containsExactly("해운대", "카페");
    }

    @Test
    void 기호만_있으면_낱말이_없다() {
        // when & then
        assertThat(new PlaceKeyword("!!!").words()).isEmpty();
    }

    @Test
    void 붙여_쓴_지역과_종류를_나눈다() {
        // when & then
        assertThat(split("경주맛집", NamedPlaces.NONE)).containsExactly("경주", "맛집");
    }

    @Test
    void 붙여_쓴_동네와_종류를_나눈다() {
        // given
        Place hongdae = PlaceFixture.store("홍대", PlaceCategory.RESTAURANT, null, 37.55, 126.92);
        NamedPlaces neighborhood = NamedPlaces.of(List.of(), Collections.nCopies(5, hongdae));

        // when & then
        assertThat(split("홍대카페", neighborhood)).containsExactly("홍대", "카페");
    }

    @Test
    void 그_이름의_장소가_있으면_나누지_않는다() {
        // given: "경주"로 시작하지만 가게 이름이다
        Place store = PlaceFixture.store("경주원조갈비", PlaceCategory.RESTAURANT, null, 37.55, 126.92);

        // when & then
        assertThat(split("경주원조식당앞", NamedPlaces.of(List.of(), List.of(store)))).containsExactly("경주원조식당앞");
    }

    @Test
    void 그_이름의_장소가_없으면_붙은_지역을_뗀다() {
        // when & then
        assertThat(split("경주불국사", NamedPlaces.NONE)).containsExactly("경주", "불국사");
        assertThat(split("신라 경주불국사", NamedPlaces.NONE)).containsExactly("신라", "경주", "불국사");
    }

    @Test
    void 지역에_붙여_쓴_쓰이지_않는_말도_뺀다() {
        // when & then
        assertThat(split("경주근처", NamedPlaces.NONE)).containsExactly("경주");
    }

    @Test
    void 마지막_낱말이_종류나_지역이면_이름을_찾지_않고_그대로_둔다() {
        // given
        NameLookup neverSearched = new NameLookup(words -> {
            throw new AssertionError(words);
        });

        // when & then
        assertThat(new PlaceKeyword("경주 카페").splitWords(REGIONS, neverSearched)).containsExactly("경주", "카페");
        assertThat(new PlaceKeyword("카페 경주").splitWords(REGIONS, neverSearched)).containsExactly("카페", "경주");
        assertThat(new PlaceKeyword("!!!").splitWords(REGIONS, neverSearched)).isEmpty();
    }

    private List<String> split(String keyword, NamedPlaces named) {
        return new PlaceKeyword(keyword).splitWords(REGIONS, new NameLookup(words -> named));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n", "\u3000"})
    void 단어가_없는_검색어는_거부한다(String value) {
        // when & then
        assertThatThrownBy(() -> new PlaceKeyword(value))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT));
    }

    @Test
    void 최대_길이까지는_허용하고_넘으면_거부한다() {
        // when & then
        assertThatCode(() -> new PlaceKeyword("가".repeat(PlaceKeyword.MAX_LENGTH))).doesNotThrowAnyException();
        assertThatThrownBy(() -> new PlaceKeyword("가".repeat(PlaceKeyword.MAX_LENGTH + 1)))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT));
    }
}
