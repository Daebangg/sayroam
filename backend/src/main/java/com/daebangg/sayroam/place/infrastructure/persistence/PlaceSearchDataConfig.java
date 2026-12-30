package com.daebangg.sayroam.place.infrastructure.persistence;

import com.daebangg.sayroam.place.domain.Coordinate;
import com.daebangg.sayroam.place.domain.Place;
import com.daebangg.sayroam.place.domain.Region;
import com.daebangg.sayroam.place.domain.RegionPath;
import com.daebangg.sayroam.place.domain.RegionTable;
import com.daebangg.sayroam.place.domain.TourPlaces;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** 장소 검색에 쓰는 데이터를 서버가 켜질 때 한 번 읽는다. 장소 데이터를 다시 적재하면 서버를 다시 켜야 한다. */
@Configuration
class PlaceSearchDataConfig {
    private static final String REGIONS_FILE = "place/regions.tsv";

    @Bean
    RegionTable regionTable() throws IOException {
        List<Region> regions = new ClassPathResource(REGIONS_FILE).getContentAsString(StandardCharsets.UTF_8).lines()
                .map(PlaceSearchDataConfig::toRegion)
                .toList();
        return new RegionTable(regions);
    }

    // 이름들(쉼표) \t 행정구역(공백) \t 위도 \t 경도 \t 장소 수
    private static Region toRegion(String line) {
        String[] columns = line.split("\t");
        return new Region(List.of(columns[0].split(",")), new RegionPath(List.of(columns[1].split(" "))),
                new Coordinate(new BigDecimal(columns[2]), new BigDecimal(columns[3])), Integer.parseInt(columns[4]));
    }

    // 요청을 받기 전에 다 읽도록 빈을 만들 때 읽는다
    @Bean
    @SuppressWarnings("unchecked")
    TourPlaces tourPlaces(EntityManager entityManager) {
        // 동점일 때 고르는 장소가 서버를 켤 때마다 달라지지 않게 순서를 정한다
        List<Place> places = entityManager.createNativeQuery("""
                SELECT p.* FROM place p WHERE p.source = 'TOUR' AND p.searchable = TRUE ORDER BY p.id
                """, Place.class).getResultList();
        TourPlaces tourPlaces = new TourPlaces();
        tourPlaces.replaceAll(places);
        return tourPlaces;
    }
}
