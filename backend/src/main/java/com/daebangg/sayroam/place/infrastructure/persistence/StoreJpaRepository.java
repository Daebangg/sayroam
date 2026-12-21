package com.daebangg.sayroam.place.infrastructure.persistence;

import com.daebangg.sayroam.place.domain.Store;
import com.daebangg.sayroam.place.domain.StoreRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public interface StoreJpaRepository extends StoreRepository, JpaRepository<Store, String> {
    @Override
    Optional<Store> findById(String id);

    @Override
    default List<Store> search(String keyword, Long destinationId) {
        // 성수동 카페 → +"성수동" +"카페". ngram이 두 글자씩 나누므로 한 글자 단어는 뺀다.
        String condition = Arrays.stream(keyword.replace('"', ' ').split("\\s+"))
                .filter(word -> word.length() >= 2)
                .map(word -> "+\"" + word + "\"")
                .collect(Collectors.joining(" "));
        return condition.isEmpty() ? List.of() : searchByCondition(condition, destinationId);
    }

    @Query(value = """
            SELECT s.*
            FROM store s
            LEFT JOIN destination d ON d.id = :destinationId
            WHERE MATCH(s.search_text) AGAINST(:condition IN BOOLEAN MODE)
              AND s.category = 'RESTAURANT'
            ORDER BY (s.latitude BETWEEN d.bounds_south AND d.bounds_north
                      AND s.longitude BETWEEN d.bounds_west AND d.bounds_east) DESC,
                     s.name, s.id
            LIMIT 10
            """, nativeQuery = true)
    List<Store> searchByCondition(@Param("condition") String condition,
                                  @Param("destinationId") Long destinationId);
}
