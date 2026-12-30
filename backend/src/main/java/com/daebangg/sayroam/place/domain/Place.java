package com.daebangg.sayroam.place.domain;

import com.daebangg.sayroam.global.entity.BaseTimeEntity;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 회원이 여행에 담은 장소. 외부 장소는 출처(source)와 원본 ID(sourceId)로 같은 장소를 한 번만 저장하고,
// 원본 분류 코드를 남겨 서비스 분류를 바꿀 때 다시 분류할 수 있게 한다.
// 회원이 지도에서 직접 고른 장소(CUSTOM)는 원본 정보 없이 이름과 좌표만 가지며 추가할 때마다 새로 저장한다.
@Entity
@Table(
        name = "place",
        uniqueConstraints = @UniqueConstraint(name = "uk_place_source", columnNames = {"source", "source_id"})
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Place extends BaseTimeEntity {
    public static final int MAX_SOURCE_ID_LENGTH = 40;
    public static final int MAX_SOURCE_CATEGORY_CODE_LENGTH = 20;
    public static final int MAX_ADDRESS_LENGTH = 255;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Getter
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Getter
    private PlaceSource source;

    // 직접 고른 장소(CUSTOM)는 NULL
    @Column(name = "source_id", length = MAX_SOURCE_ID_LENGTH)
    @Getter
    private String sourceId;

    @Embedded
    @Getter
    private PlaceName name;

    // 직접 고른 장소(CUSTOM)는 NULL
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    @Getter
    private PlaceCategory category;

    // 직접 고른 장소(CUSTOM)는 NULL
    @Column(name = "source_category_code", length = MAX_SOURCE_CATEGORY_CODE_LENGTH)
    @Getter
    private String sourceCategoryCode;

    // 출처에 주소가 없으면 NULL
    @Column(length = MAX_ADDRESS_LENGTH)
    @Getter
    private String address;

    @Embedded
    @Getter
    private Coordinate coordinate;

    // 데이터를 적재할 때만 채운다. 사진이 없거나 직접 고른 장소(CUSTOM)는 NULL
    @Column(name = "thumbnail_url", length = 255)
    @Getter
    private String thumbnailUrl;

    // 얼마나 널리 알려진 곳인지. 데이터를 적재할 때만 채우며 모르면 0
    @Column(nullable = false)
    @Getter
    private int popularity;

    private Place(PlaceSource source, String sourceId, PlaceName name, PlaceCategory category,
                  String sourceCategoryCode, String address, Coordinate coordinate) {
        if (name == null || coordinate == null) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        this.source = source;
        this.sourceId = sourceId;
        this.name = name;
        this.category = category;
        this.sourceCategoryCode = sourceCategoryCode;
        this.address = address;
        this.coordinate = coordinate;
    }

    public static Place tour(String sourceId, PlaceName name, PlaceCategory category,
                             String sourceCategoryCode, String address, Coordinate coordinate) {
        return createFromSource(PlaceSource.TOUR, sourceId, name, category, sourceCategoryCode, address, coordinate);
    }

    public static Place store(String sourceId, PlaceName name, PlaceCategory category,
                              String sourceCategoryCode, String address, Coordinate coordinate) {
        return createFromSource(PlaceSource.STORE, sourceId, name, category, sourceCategoryCode, address, coordinate);
    }

    private static Place createFromSource(PlaceSource source, String sourceId, PlaceName name, PlaceCategory category,
                                          String sourceCategoryCode, String address, Coordinate coordinate) {
        if (category == null) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        requireText(sourceId, MAX_SOURCE_ID_LENGTH);
        requireText(sourceCategoryCode, MAX_SOURCE_CATEGORY_CODE_LENGTH);
        if (address != null && address.length() > MAX_ADDRESS_LENGTH) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        return new Place(source, sourceId, name, category, sourceCategoryCode, address, coordinate);
    }

    private static void requireText(String value, int maxLength) {
        if (value == null || value.isBlank() || value.length() > maxLength) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    public static Place custom(PlaceName name, Coordinate coordinate) {
        return new Place(PlaceSource.CUSTOM, null, name, null, null, null, coordinate);
    }

    public boolean isTourSpot() {
        return source == PlaceSource.TOUR && category.isTourSpot();
    }
}
