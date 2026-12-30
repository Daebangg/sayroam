package com.daebangg.sayroam.place.application.service;

import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.place.PlaceRows;
import com.daebangg.sayroam.place.application.dto.PlaceSearchItem;
import com.daebangg.sayroam.place.application.dto.PlaceSearchQuery;
import com.daebangg.sayroam.place.domain.Coordinate;
import com.daebangg.sayroam.place.domain.Place;
import com.daebangg.sayroam.place.domain.PlaceCategory;
import com.daebangg.sayroam.place.domain.PlaceKeyword;
import com.daebangg.sayroam.place.domain.PlaceName;
import com.daebangg.sayroam.place.domain.PlaceSource;
import com.daebangg.sayroam.place.domain.TourPlaces;
import com.daebangg.sayroam.place.domain.error.PlaceErrorCode;
import com.daebangg.sayroam.place.infrastructure.persistence.PlaceJpaRepository;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlaceServiceTest extends DatabaseIntegrationTest {
    private static final String SOURCE_ID = "126081";
    private static final Coordinate COORDINATE = new Coordinate(new BigDecimal("35.1786"), new BigDecimal("129.1997"));
    private static final double LATITUDE = 37.5;
    private static final double LONGITUDE = 127.0;
    private static final Coordinate CENTER = coordinate(LATITUDE, LONGITUDE);
    private static final String SEOUL_ADDRESS = "서울특별시 강남구 1";
    private static final String GYEONGJU_ADDRESS = "경상북도 경주시 1";

    @Autowired
    PlaceService placeService;

    @Autowired
    PlaceJpaRepository placeJpaRepository;

    @Autowired
    TourPlaces tourPlaces;

    @Autowired
    JdbcTemplate jdbc;

    PlaceRows rows;

    @BeforeEach
    void setUp() {
        rows = new PlaceRows(jdbc);
    }

    @AfterEach
    void cleanUp() {
        placeJpaRepository.deleteAllInBatch();
        tourPlaces.replaceAll(List.of());
    }

    @Test
    void 저장된_장소를_담으면_그_장소를_준다() {
        // given
        Long savedId = placeJpaRepository.save(tourPlace(SOURCE_ID)).getId();

        // when
        Long placeId = placeService.register(PlaceSource.TOUR, SOURCE_ID);

        // then
        assertThat(placeId).isEqualTo(savedId);
        assertThat(placeJpaRepository.count()).isEqualTo(1);
    }

    @ParameterizedTest
    @EnumSource(PlaceSource.class)
    void 저장되지_않은_장소는_PLACE_NOT_FOUND로_거부하고_저장하지_않는다(PlaceSource source) {
        // when & then
        assertThatThrownBy(() -> placeService.register(source, SOURCE_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(PlaceErrorCode.PLACE_NOT_FOUND));
        assertThat(placeJpaRepository.count()).isZero();
    }

    @Test
    void 직접_추가한_장소는_출처를_CUSTOM으로_저장한다() {
        // when
        Long placeId = placeService.registerCustom("숙소", COORDINATE);

        // then
        assertThat(placeJpaRepository.findById(placeId)).isPresent();
        assertThat(placeJpaRepository.countBySource(PlaceSource.CUSTOM)).isEqualTo(1);
    }

    @Test
    void 같은_이름과_좌표로_직접_추가해도_장소를_각각_저장한다() {
        // given
        Long firstId = placeService.registerCustom("숙소", COORDINATE);

        // when
        Long secondId = placeService.registerCustom("숙소", COORDINATE);

        // then
        assertThat(secondId).isNotEqualTo(firstId);
        assertThat(placeJpaRepository.count()).isEqualTo(2);
    }

    @Test
    void 멀리_있는_유명한_관광지도_이름으로_찾는다() {
        // given
        String temple = tour("불국사", GYEONGJU_ADDRESS, 35.79, 129.33, 60);
        String restaurant = store("불국사식당", SEOUL_ADDRESS, 0.01);

        // when & then
        assertThat(search("불국사")).containsExactly(temple, restaurant);
    }

    @Test
    void 첫_낱말이_한_글자여도_멀리_있는_관광지를_찾는다() {
        // given
        String theBay = tour("더베이101", "부산광역시 해운대구 1", 35.156, 129.152, 0);

        // when & then
        assertThat(search("더 베이 101")).containsExactly(theBay);
    }

    @Test
    void 종류만_말하면_지도에서_가까운_순으로_준다() {
        // given
        String second = store("숲카페", SEOUL_ADDRESS, 0.02);
        String first = store("역카페", SEOUL_ADDRESS, 0.01);
        store("국밥집", SEOUL_ADDRESS, 0.001);

        // when & then
        assertThat(search("카페")).containsExactly(first, second);
    }

    @Test
    void 가까이에_다섯_곳이_없으면_20km까지_찾는다() {
        // given
        String near = store("역카페", SEOUL_ADDRESS, 0.01);
        String within20km = store("숲카페", SEOUL_ADDRESS, 0.15);
        store("바다카페", SEOUL_ADDRESS, 0.25);

        // when & then
        assertThat(search("카페")).containsExactly(near, within20km);
    }

    @Test
    void 최대_다섯_곳만_준다() {
        // given
        for (int i = 0; i < 6; i++) {
            store("카페 " + i, SEOUL_ADDRESS, 0.01);
        }

        // when & then
        assertThat(search("카페")).hasSize(5);
    }

    @Test
    void 지역과_종류를_붙여_써도_그_지역에서_찾는다() {
        // given
        String gyeongju = rows.store("경주국밥", PlaceCategory.RESTAURANT, GYEONGJU_ADDRESS, 35.84, 129.21);
        store("서울국밥", SEOUL_ADDRESS, 0.01);

        // when & then
        assertThat(search("경주맛집")).containsExactly(gyeongju);
    }

    @Test
    void 지도가_이미_그_지역이면_지도_중심에서_가까운_순으로_준다() {
        // given: 지도는 경주 가운데가 아니라 불국사 앞에 있다
        Coordinate bulguksa = coordinate(35.79, 129.33);
        tour("불국사", GYEONGJU_ADDRESS, 35.79, 129.33, 60);
        String center = rows.store("시내국밥", PlaceCategory.RESTAURANT, GYEONGJU_ADDRESS, 35.84, 129.21);
        String nearby = rows.store("불국국밥", PlaceCategory.RESTAURANT, GYEONGJU_ADDRESS, 35.791, 129.331);

        // when & then
        assertThat(search("경주 맛집", bulguksa)).containsExactly(nearby, center);
    }

    @Test
    void 지역의_관광지는_유명한_순으로_준다() {
        // given
        String unknown = tour("황촌마을", GYEONGJU_ADDRESS, 35.84, 129.21, 0);
        String famous = tour("불국사", GYEONGJU_ADDRESS, 35.79, 129.33, 60);
        tour("경복궁", SEOUL_ADDRESS, 37.58, 126.98, 90);

        // when & then
        assertThat(search("경주 관광지")).containsExactly(famous, unknown);
        assertThat(search("경주")).containsExactly(famous, unknown);
    }

    @Test
    void 근처에_없는_이름과_종류를_말하면_이름이_몰린_자리로_옮긴다() {
        // given
        for (int i = 0; i < 5; i++) {
            rows.store("황리단길 상점 " + i, PlaceCategory.SHOPPING, GYEONGJU_ADDRESS, 35.837, 129.21);
        }
        String cafe = rows.store("한옥카페", PlaceCategory.RESTAURANT, GYEONGJU_ADDRESS, 35.838, 129.21);
        store("역카페", SEOUL_ADDRESS, 0.01);

        // when & then
        assertThat(search("황리단길 카페")).containsExactly(cafe);
        assertThat(search("황리단길카페")).containsExactly(cafe);
    }

    @Test
    void 이름으로_못_찾으면_첫_낱말의_동네에서_나머지_낱말을_찾는다() {
        // given
        rows.store("홍대입구 공방", PlaceCategory.SHOPPING, SEOUL_ADDRESS, 37.556, 126.923);
        String shabu = rows.storeWithText("모두애", "모두애 서교동 샤브샤브", 37.557, 126.924);

        // when & then
        assertThat(search("홍대 샤브샤브")).containsExactly(shabu);
    }

    @Test
    void 숨긴_장소와_직접_추가한_장소는_주지_않는다() {
        // given
        rows.hidden("STORE", "송정해수욕장", LATITUDE, LONGITUDE);
        placeService.registerCustom("송정해수욕장", CENTER);

        // when & then
        assertThat(search("송정해수욕장")).isEmpty();
    }

    @Test
    void 기호뿐인_검색어는_빈_결과를_준다() {
        // when & then
        assertThat(search("!!!")).isEmpty();
    }

    @Test
    void 검색_결과에_출처와_사진을_담는다() {
        // given
        String sourceId = tour("경복궁", SEOUL_ADDRESS, 37.5, 127.0, 0);
        loadTourPlaces();

        // when
        List<PlaceSearchItem> items = placeService.search(new PlaceSearchQuery(new PlaceKeyword("경복궁"), CENTER));

        // then
        assertThat(items).singleElement().satisfies(item -> {
            assertThat(item.source()).isEqualTo(PlaceSource.TOUR);
            assertThat(item.sourceId()).isEqualTo(sourceId);
            assertThat(item.name()).isEqualTo("경복궁");
            assertThat(item.category()).isEqualTo(PlaceCategory.ATTRACTION);
            assertThat(item.address()).isEqualTo(SEOUL_ADDRESS);
            assertThat(item.latitude()).isEqualByComparingTo("37.5");
            assertThat(item.longitude()).isEqualByComparingTo("127");
            assertThat(item.thumbnailUrl()).isEqualTo("https://example.com/" + sourceId + ".jpg");
        });
    }

    private String store(String name, String address, double degreesNorth) {
        return rows.store(name, PlaceCategory.RESTAURANT, address, LATITUDE + degreesNorth, LONGITUDE);
    }

    private String tour(String name, String address, double latitude, double longitude, int popularity) {
        return rows.tour(name, PlaceCategory.ATTRACTION, address, latitude, longitude, popularity);
    }

    private List<String> search(String keyword) {
        return search(keyword, CENTER);
    }

    private List<String> search(String keyword, Coordinate center) {
        loadTourPlaces();
        return placeService.search(new PlaceSearchQuery(new PlaceKeyword(keyword), center)).stream()
                .map(PlaceSearchItem::sourceId)
                .toList();
    }

    // 관광공사 장소는 서버를 켤 때 메모리에 올리므로 방금 넣은 장소를 다시 올린다
    private void loadTourPlaces() {
        tourPlaces.replaceAll(placeJpaRepository.findAll().stream()
                .filter(place -> place.getSource() == PlaceSource.TOUR)
                .toList());
    }

    private static Coordinate coordinate(double latitude, double longitude) {
        return new Coordinate(BigDecimal.valueOf(latitude), BigDecimal.valueOf(longitude));
    }

    private Place tourPlace(String sourceId) {
        return Place.tour(sourceId, new PlaceName("송정해수욕장"),
                PlaceCategory.ATTRACTION, "12", "부산광역시 해운대구 송정해변로 62", COORDINATE);
    }
}
