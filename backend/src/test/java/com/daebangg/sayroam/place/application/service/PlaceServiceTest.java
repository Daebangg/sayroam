package com.daebangg.sayroam.place.application.service;

import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.place.application.port.out.PlaceCatalog;
import com.daebangg.sayroam.place.domain.Coordinate;
import com.daebangg.sayroam.place.domain.Place;
import com.daebangg.sayroam.place.domain.PlaceCategory;
import com.daebangg.sayroam.place.domain.PlaceName;
import com.daebangg.sayroam.place.domain.PlaceSource;
import com.daebangg.sayroam.place.domain.error.PlaceErrorCode;
import com.daebangg.sayroam.place.infrastructure.persistence.PlaceJpaRepository;
import com.daebangg.sayroam.place.infrastructure.persistence.StoreJpaRepository;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class PlaceServiceTest extends DatabaseIntegrationTest {
    private static final String SOURCE_ID = "126081";
    private static final String STORE_ID = "MA0101202510A0009370";
    private static final Coordinate COORDINATE = new Coordinate(new BigDecimal("35.1786"), new BigDecimal("129.1997"));

    @Autowired
    PlaceService placeService;

    @Autowired
    PlaceJpaRepository placeJpaRepository;

    @Autowired
    StoreJpaRepository storeJpaRepository;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TransactionTemplate transactionTemplate;

    @MockitoBean
    PlaceCatalog placeCatalog;

    @AfterEach
    void cleanUp() {
        placeJpaRepository.deleteAllInBatch();
        storeJpaRepository.deleteAllInBatch();
    }

    @Test
    void 처음_담는_장소는_상세_조회해_저장한다() {
        // given
        given(placeCatalog.find(SOURCE_ID)).willReturn(Optional.of(tourPlace(SOURCE_ID)));

        // when
        Long placeId = placeService.register(PlaceSource.TOUR, SOURCE_ID);

        // then
        assertThat(placeJpaRepository.findById(placeId)).isPresent();
        assertThat(placeJpaRepository.count()).isEqualTo(1);
    }

    @Test
    void 이미_저장된_장소는_다시_조회하지_않고_같은_장소를_준다() {
        // given
        Long savedId = placeJpaRepository.save(tourPlace(SOURCE_ID)).getId();

        // when
        Long placeId = placeService.register(PlaceSource.TOUR, SOURCE_ID);

        // then
        assertThat(placeId).isEqualTo(savedId);
        assertThat(placeJpaRepository.count()).isEqualTo(1);
        verify(placeCatalog, never()).find(any());
    }

    @Test
    void 같은_장소를_동시에_처음_담아도_모두_같은_장소를_준다() {
        // given
        CyclicBarrier bothNotFound = new CyclicBarrier(2);
        given(placeCatalog.find(SOURCE_ID)).willAnswer(invocation -> {
            // 두 요청 모두 저장된 장소가 없다고 확인한 뒤에 저장하게 한다.
            bothNotFound.await(10, TimeUnit.SECONDS);
            return Optional.of(tourPlace(SOURCE_ID));
        });

        // when
        CompletableFuture<Long> first = CompletableFuture.supplyAsync(
                () -> placeService.register(PlaceSource.TOUR, SOURCE_ID), Thread::startVirtualThread);
        CompletableFuture<Long> second = CompletableFuture.supplyAsync(
                () -> placeService.register(PlaceSource.TOUR, SOURCE_ID), Thread::startVirtualThread);
        Long firstId = first.orTimeout(30, TimeUnit.SECONDS).join();
        Long secondId = second.orTimeout(30, TimeUnit.SECONDS).join();

        // then
        assertThat(firstId).isEqualTo(secondId);
        assertThat(placeJpaRepository.count()).isEqualTo(1);
    }

    @Test
    void TourAPI에서_찾을_수_없는_장소면_PLACE_NOT_FOUND로_거부한다() {
        // given
        given(placeCatalog.find(SOURCE_ID)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> placeService.register(PlaceSource.TOUR, SOURCE_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(PlaceErrorCode.PLACE_NOT_FOUND));
        assertThat(placeJpaRepository.count()).isZero();
    }

    @Test
    void 가게를_장소로_저장한다() {
        // given
        saveStore();

        // when
        Long placeId = placeService.register(PlaceSource.STORE, STORE_ID);

        // then
        Place expected = storeJpaRepository.findById(STORE_ID).orElseThrow().toPlace();
        assertThat(placeJpaRepository.findById(placeId).orElseThrow())
                .usingRecursiveComparison()
                .ignoringFields("id", "createdAt", "updatedAt")
                .ignoringFieldsMatchingRegexes(".*_hibernate_.*")
                .isEqualTo(expected);
        assertThat(placeJpaRepository.countBySource(PlaceSource.STORE)).isEqualTo(1);
        verify(placeCatalog, never()).find(any());
    }

    @Test
    void 같은_가게를_동시에_처음_담아도_모두_같은_장소를_준다() {
        // given
        saveStore();
        CyclicBarrier bothNotFound = new CyclicBarrier(2);

        // when
        CompletableFuture<Long> first = CompletableFuture.supplyAsync(
                () -> registerStoreAfter(bothNotFound), Thread::startVirtualThread);
        CompletableFuture<Long> second = CompletableFuture.supplyAsync(
                () -> registerStoreAfter(bothNotFound), Thread::startVirtualThread);
        Long firstId = first.orTimeout(30, TimeUnit.SECONDS).join();
        Long secondId = second.orTimeout(30, TimeUnit.SECONDS).join();

        // then
        assertThat(firstId).isEqualTo(secondId);
        assertThat(placeJpaRepository.countBySource(PlaceSource.STORE)).isEqualTo(1);
    }

    @Test
    void 저장된_가게는_목록에서_사라져도_다시_쓴다() {
        // given
        saveStore();
        Long savedId = placeService.register(PlaceSource.STORE, STORE_ID);
        storeJpaRepository.deleteAllInBatch();

        // when
        Long placeId = placeService.register(PlaceSource.STORE, STORE_ID);

        // then
        assertThat(placeId).isEqualTo(savedId);
        assertThat(placeJpaRepository.count()).isEqualTo(1);
    }

    @Test
    void 없는_가게는_거부한다() {
        // when & then
        assertThatThrownBy(() -> placeService.register(PlaceSource.STORE, STORE_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(PlaceErrorCode.PLACE_NOT_FOUND));
        assertThat(placeJpaRepository.count()).isZero();
    }

    @Test
    void 직접_추가한_장소는_번호로_담을_수_없다() {
        // when & then
        assertThatThrownBy(() -> placeService.register(PlaceSource.CUSTOM, "1"))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT));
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

    // 두 트랜잭션이 모두 저장된 가게가 없는 시점을 읽은 뒤 담게 해, 항상 동시에 처음 담는 상황을 만든다.
    private Long registerStoreAfter(CyclicBarrier bothNotFound) {
        return transactionTemplate.execute(status -> {
            assertThat(placeJpaRepository.findBySourceAndSourceId(PlaceSource.STORE, STORE_ID)).isEmpty();
            try {
                bothNotFound.await(10, TimeUnit.SECONDS);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            return placeService.register(PlaceSource.STORE, STORE_ID);
        });
    }

    // 앱은 가게를 읽기만 하고 search_text는 매핑하지 않아 SQL로 넣는다.
    private void saveStore() {
        jdbc.update("""
                INSERT INTO store (id, name, category, industry_code, address, latitude, longitude, search_text)
                VALUES (?, '비움안국', 'RESTAURANT', 'I20401', '서울특별시 종로구 북촌로4길 8',
                    37.5789, 126.9861, '비움안국 서울특별시 종로구 경양식')
                """, STORE_ID);
    }

    private Place tourPlace(String sourceId) {
        return Place.tour(sourceId, new PlaceName("송정해수욕장"),
                PlaceCategory.ATTRACTION, "12", "부산광역시 해운대구 송정해변로 62", COORDINATE);
    }
}