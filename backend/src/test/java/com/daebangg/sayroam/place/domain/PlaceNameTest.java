package com.daebangg.sayroam.place.domain;

import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.place.domain.error.PlaceErrorCode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlaceNameTest {

    @Test
    void 앞뒤_공백을_지운다() {
        // when
        PlaceName placeName = PlaceName.from("  메가커피 송정점 ");

        // then
        assertThat(placeName.value()).isEqualTo("메가커피 송정점");
    }

    @Test
    void 이름이_비어_있으면_거부한다() {
        // when & then
        assertThatThrownBy(() -> PlaceName.from(null))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(PlaceErrorCode.PLACE_NAME_REQUIRED));
        assertThatThrownBy(() -> PlaceName.from("   "))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(PlaceErrorCode.PLACE_NAME_REQUIRED));
    }

    @Test
    void 최대_길이를_넘으면_거부한다() {
        // given
        String tooLongName = "가".repeat(PlaceName.MAX_LENGTH + 1);

        // when & then
        assertThatThrownBy(() -> PlaceName.from(tooLongName))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(PlaceErrorCode.PLACE_NAME_TOO_LONG));
    }

    @Test
    void 기호와_공백을_빼고_붙인_이름을_준다() {
        // when & then
        assertThat(new PlaceName("경주 불국사 [유네스코]").joined()).isEqualTo("경주불국사유네스코");
    }

    @Test
    void 이름이_같으면_닮은_정도가_1이다() {
        // when & then
        assertThat(new PlaceName("경주 불국사").likenessTo("경주불국사")).isEqualTo(1.0);
    }

    @Test
    void 겹치는_글자가_많을수록_더_닮았다() {
        // given
        PlaceName temple = new PlaceName("불국사");
        PlaceName shop = new PlaceName("불국사앞 기념품점");

        // when & then
        assertThat(temple.likenessTo("불국사")).isGreaterThan(shop.likenessTo("불국사"));
        assertThat(shop.likenessTo("불국사")).isPositive();
        assertThat(shop.likenessTo("경복궁")).isZero();
    }

    @Test
    void 찾는_이름이_없으면_닮은_정도가_0이다() {
        // when & then
        assertThat(new PlaceName("불국사").likenessTo("")).isZero();
        assertThat(new PlaceName("궁").likenessTo("")).isZero();
    }
}
