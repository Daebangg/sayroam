package com.daebangg.sayroam.place.infrastructure.persistence;

import com.daebangg.sayroam.place.domain.Coordinate;
import com.daebangg.sayroam.place.domain.NamedPlaces;
import com.daebangg.sayroam.place.domain.Place;
import com.daebangg.sayroam.place.domain.Region;
import com.daebangg.sayroam.place.domain.RegionPath;
import com.daebangg.sayroam.place.domain.SearchArea;
import com.daebangg.sayroam.place.domain.SearchKind;
import com.daebangg.sayroam.place.domain.TourPlaces;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.stream.Stream;

/** 관광공사 장소는 메모리(TourPlaces)에서, 가게와 근처 장소는 DB에서 찾는다. 검색어는 SQL에 붙이지 않고 모두 파라미터로 넘긴다. */
@RequiredArgsConstructor
class PlaceRepositoryCustomImpl implements PlaceRepositoryCustom {
    private static final int NEARBY_LIMIT = 100;
    // 한 글자로 시작하는 가게는 너무 많아 찾지 않는다
    private static final int MIN_STORE_PREFIX_LENGTH = 2;

    private final EntityManager entityManager;
    private final TourPlaces tourPlaces;

    @Override
    public NamedPlaces findNamed(List<String> words) {
        return NamedPlaces.of(tourPlaces.findNamed(words), findNamedStores(words));
    }

    @SuppressWarnings("unchecked")
    private List<Place> findNamedStores(List<String> words) {
        if (words.getFirst().length() < MIN_STORE_PREFIX_LENGTH) {
            return List.of();
        }
        Query query = entityManager.createNativeQuery("""
                SELECT p.* FROM place p FORCE INDEX (ix_place_name)
                WHERE p.name LIKE ?%s
                  AND p.source = 'STORE' AND p.searchable = TRUE
                LIMIT %d
                """.formatted(" AND p.name LIKE ?".repeat(words.size() - 1), NamedPlaces.MAX_STORES + 1), Place.class);
        query.setParameter(1, words.getFirst() + "%");
        for (int i = 1; i < words.size(); i++) {
            query.setParameter(i + 1, contains(words.get(i)));
        }
        return query.getResultList();
    }

    // 인덱스만 읽어 가까운 곳을 고른 뒤 그 장소들만 테이블에서 읽는다
    @Override
    @SuppressWarnings("unchecked")
    public List<Place> findNearby(List<String> words, SearchKind kind, SearchArea area) {
        List<String> texts = Stream.concat(words.stream(), Stream.of(kind.industry()))
                .filter(text -> !text.isEmpty())
                .toList();
        List<String> categories = kind.categories().stream().map(Enum::name).toList();
        String distance = "POW(%1$s.latitude - :latitude, 2) + POW((%1$s.longitude - :longitude) * :longitudeScale, 2)";
        StringBuilder conditions = new StringBuilder();
        for (int i = 0; i < texts.size(); i++) {
            conditions.append(" AND n.search_text LIKE :text").append(i);
        }
        if (!categories.isEmpty()) {
            conditions.append(" AND n.category IN (:categories)");
        }
        Query query = entityManager.createNativeQuery("""
                SELECT p.* FROM (
                    SELECT n.id FROM place n FORCE INDEX (ix_place_nearby)
                    WHERE n.latitude BETWEEN :minLatitude AND :maxLatitude
                      AND n.longitude BETWEEN :minLongitude AND :maxLongitude
                      AND n.searchable = TRUE%s
                    ORDER BY %s
                    LIMIT %d
                ) nearest
                JOIN place p ON p.id = nearest.id
                ORDER BY %s
                """.formatted(conditions, distance.formatted("n"), NEARBY_LIMIT, distance.formatted("p")), Place.class);
        for (int i = 0; i < texts.size(); i++) {
            query.setParameter("text" + i, contains(texts.get(i)));
        }
        if (!categories.isEmpty()) {
            query.setParameter("categories", categories);
        }
        return query.setParameter("minLatitude", area.minLatitude())
                .setParameter("maxLatitude", area.maxLatitude())
                .setParameter("minLongitude", area.minLongitude())
                .setParameter("maxLongitude", area.maxLongitude())
                .setParameter("latitude", area.center().latitude())
                .setParameter("longitude", area.center().longitude())
                .setParameter("longitudeScale", area.center().longitudeScale())
                .getResultList();
    }

    @Override
    public List<Place> findFamousSights(Region region, int size) {
        return tourPlaces.findFamousSights(region, size);
    }

    @Override
    public RegionPath findRegionPathAt(Coordinate coordinate) {
        return tourPlaces.regionPathAt(coordinate);
    }

    // 낱말은 글자와 숫자로만 이루어져 LIKE의 특수문자(%, _)가 없다
    private static String contains(String text) {
        return "%" + text + "%";
    }
}
