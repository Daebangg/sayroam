package com.daebangg.sayroam.place.domain;

import java.util.List;
import java.util.Optional;

public interface PlaceRepository {
    <S extends Place> S save(S place);

    Optional<Place> findBySourceAndSourceId(PlaceSource source, String sourceId);

    /** 전국에서 이름으로 찾는다. 관광공사 장소는 이름 어디든, 가게는 이름이 두 글자 이상인 첫 낱말로 시작해야 한다. */
    NamedPlaces findNamed(List<String> words);

    /** 이름·동·업종에 낱말이 모두 있는 장소를 가까운 순으로 찾는다. */
    List<Place> findNearby(List<String> words, SearchKind kind, SearchArea area);

    /** 지역의 관광지를 유명한 순으로 찾는다. */
    List<Place> findFamousSights(Region region, int size);

    RegionPath findRegionPathAt(Coordinate coordinate);
}
