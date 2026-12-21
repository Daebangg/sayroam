package com.daebangg.sayroam.place.application.service;

import com.daebangg.sayroam.place.application.dto.PlaceSearchItem;
import com.daebangg.sayroam.place.infrastructure.persistence.StoreJpaRepository;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

// FULLTEXT는 커밋된 행만 찾으므로 @Transactional로 롤백하지 않고 직접 지운다.
class StoreServiceTest extends DatabaseIntegrationTest {
    private static final String JEJU = "33.4996, 126.5312";
    private static final String SEOUL = "37.5445, 127.0560";

    @Autowired
    StoreService storeService;

    @Autowired
    StoreJpaRepository storeJpaRepository;

    @Autowired
    JdbcTemplate jdbc;

    private Long jejuId;

    @BeforeEach
    void setUp() {
        jejuId = jdbc.queryForObject("SELECT id FROM destination WHERE name = '제주'", Long.class);
    }

    @AfterEach
    void cleanUp() {
        storeJpaRepository.deleteAllInBatch();
    }

    @Test
    void 이름_일부로_찾는다() {
        // given
        saveStore("1", "비움안국", "RESTAURANT", SEOUL, "비움안국 종로구 경양식");

        // when & then
        assertThat(storeService.search("안국", jejuId)).extracting(PlaceSearchItem::name).containsExactly("비움안국");
    }

    @Test
    void 모든_단어가_있는_가게만_찾는다() {
        // given
        saveStore("1", "센터커피", "RESTAURANT", SEOUL, "센터커피 성수동 카페");
        saveStore("2", "성수횟집", "RESTAURANT", SEOUL, "성수횟집 성수동 횟집");
        saveStore("3", "바다커피", "RESTAURANT", JEJU, "바다커피 제주시 카페");

        // when & then
        assertThat(storeService.search("성수동 카페", jejuId)).extracting(PlaceSearchItem::name).containsExactly("센터커피");
    }

    @Test
    void 여행지_안의_가게를_먼저_보여준다() {
        // given
        saveStore("1", "가나커피", "RESTAURANT", SEOUL, "가나커피 성수동 카페");
        saveStore("2", "하늘커피", "RESTAURANT", JEJU, "하늘커피 제주시 카페");

        // when & then
        assertThat(storeService.search("카페", jejuId)).extracting(PlaceSearchItem::name)
                .containsExactly("하늘커피", "가나커피");
    }

    @Test
    void 숙박은_찾지_않는다() {
        // given
        saveStore("1", "바다호텔", "LODGING", JEJU, "바다호텔 제주시 호텔");

        // when & then
        assertThat(storeService.search("바다호텔", jejuId)).isEmpty();
    }

    @Test
    void 최대_10개만_보여준다() {
        // given
        for (int i = 0; i < 11; i++) {
            saveStore(String.valueOf(i), "커피" + i, "RESTAURANT", JEJU, "커피" + i + " 제주시 카페");
        }

        // when & then
        assertThat(storeService.search("카페", jejuId)).hasSize(10);
    }

    // MySQL 기본 불용어(a, i 등)가 켜져 있으면 cafe가 fe로만 검색되어 coffee도 나온다.
    @ParameterizedTest
    @ValueSource(strings = {"cafe", "bar"})
    void 영어_이름도_정확히_찾는다(String keyword) {
        // given
        saveStore("1", "Cafe Bar", "RESTAURANT", SEOUL, "Cafe Bar 성수동 카페");
        saveStore("2", "Coffee", "RESTAURANT", SEOUL, "Coffee 성수동 카페");

        // when & then
        assertThat(storeService.search(keyword, jejuId)).extracting(PlaceSearchItem::name).containsExactly("Cafe Bar");
    }

    @Test
    void 한_글자_단어는_빼고_찾는다() {
        // given
        saveStore("1", "센터커피", "RESTAURANT", SEOUL, "센터커피 성수동 카페");

        // when & then
        assertThat(storeService.search("성수동 집", jejuId)).hasSize(1);
        assertThat(storeService.search("집", jejuId)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"성수동 \"카페\"", "\"성수동 카페"})
    void 따옴표가_섞여도_찾는다(String keyword) {
        // given
        saveStore("1", "센터커피", "RESTAURANT", SEOUL, "센터커피 성수동 카페");

        // when & then
        assertThat(storeService.search(keyword, jejuId)).hasSize(1);
    }

    // 앱은 가게를 읽기만 하고 search_text는 매핑하지 않아 SQL로 넣는다. 좌표는 위 상수만 받는다.
    private void saveStore(String id, String name, String category, String coordinate, String searchText) {
        jdbc.update("""
                INSERT INTO store (id, name, category, industry_code, address, latitude, longitude, search_text)
                VALUES (?, ?, ?, 'I20401', '주소', %s, ?)
                """.formatted(coordinate), id, name, category, searchText);
    }
}
