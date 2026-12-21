package com.daebangg.sayroam.place.domain;

import java.util.Optional;

public interface PlaceRepository {
    <S extends Place> S save(S place);

    /** 같은 출처·원본 ID의 장소가 이미 있으면 그대로 두고, 없으면 저장한다. */
    void saveIfAbsent(Place place);

    Optional<Place> findBySourceAndSourceId(PlaceSource source, String sourceId);

    /** 이 트랜잭션이 시작된 뒤 다른 요청이 저장한 장소까지 찾는다. */
    Optional<Place> findLatestBySourceAndSourceId(PlaceSource source, String sourceId);
}
