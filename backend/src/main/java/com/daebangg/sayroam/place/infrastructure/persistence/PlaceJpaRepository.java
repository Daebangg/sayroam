package com.daebangg.sayroam.place.infrastructure.persistence;

import com.daebangg.sayroam.place.domain.Place;
import com.daebangg.sayroam.place.domain.PlaceRepository;
import com.daebangg.sayroam.place.domain.PlaceSource;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PlaceJpaRepository extends PlaceRepository, JpaRepository<Place, Long> {
    @Override
    <S extends Place> S save(S place);

    @Override
    Optional<Place> findBySourceAndSourceId(PlaceSource source, String sourceId);

    // 동시에 처음 담아도 유니크 위반으로 실패하지 않게 한다. id = id는 이미 있는 장소를 바꾸지 않는다.
    // JPA 감사 시각과 같이 UTC로 저장한다.
    @Override
    @Modifying
    @Query(value = """
            INSERT INTO place
                (source, source_id, name, category, source_category_code, address, latitude, longitude,
                 created_at, updated_at)
            VALUES (:#{#place.source.name()}, :#{#place.sourceId}, :#{#place.name.value()}, :#{#place.category.name()},
                    :#{#place.sourceCategoryCode}, :#{#place.address},
                    :#{#place.coordinate.latitude()}, :#{#place.coordinate.longitude()},
                    UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
            ON DUPLICATE KEY UPDATE id = id
            """, nativeQuery = true)
    void saveIfAbsent(@Param("place") Place place);

    // 일반 조회는 트랜잭션이 처음 읽은 시점만 보므로, 잠금 조회로 방금 커밋된 장소를 읽는다.
    @Override
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select p from Place p where p.source = :source and p.sourceId = :sourceId")
    Optional<Place> findLatestBySourceAndSourceId(@Param("source") PlaceSource source, @Param("sourceId") String sourceId);

    long countBySource(PlaceSource source);
}
