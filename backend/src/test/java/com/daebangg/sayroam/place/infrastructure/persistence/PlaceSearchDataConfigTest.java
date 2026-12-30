package com.daebangg.sayroam.place.infrastructure.persistence;

import com.daebangg.sayroam.place.PlaceRows;
import com.daebangg.sayroam.place.domain.PlaceCategory;
import com.daebangg.sayroam.place.domain.TourPlaces;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
class PlaceSearchDataConfigTest extends DatabaseIntegrationTest {

    @Autowired
    EntityManager entityManager;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void 검색에_보이는_관광공사_장소만_메모리에_올린다() {
        // given
        PlaceRows rows = new PlaceRows(jdbc);
        String tour = rows.tour("불국사", PlaceCategory.ATTRACTION, null, 35.79, 129.33, 60);
        rows.hidden("TOUR", "불국사 옛터", 35.79, 129.33);
        rows.store("불국사식당", PlaceCategory.RESTAURANT, null, 35.79, 129.33);

        // when
        TourPlaces tourPlaces = new PlaceSearchDataConfig().tourPlaces(entityManager);

        // then
        assertThat(tourPlaces.findNamed(List.of("불국사"))).singleElement().satisfies(place -> {
            assertThat(place.getSourceId()).isEqualTo(tour);
            assertThat(place.getPopularity()).isEqualTo(60);
        });
    }
}
