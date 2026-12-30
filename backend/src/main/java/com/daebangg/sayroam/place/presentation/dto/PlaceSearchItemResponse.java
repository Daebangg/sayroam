package com.daebangg.sayroam.place.presentation.dto;

import com.daebangg.sayroam.place.application.dto.PlaceSearchItem;
import com.daebangg.sayroam.place.domain.PlaceCategory;
import com.daebangg.sayroam.place.domain.PlaceSource;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(requiredProperties = {"source", "sourceId", "name", "category", "address", "latitude", "longitude",
        "thumbnailUrl"})
public record PlaceSearchItemResponse(
        @Schema(description = "출처. 여행에 담을 때 사용", example = "TOUR", allowableValues = {"TOUR", "STORE"})
        PlaceSource source,
        @Schema(description = "출처의 장소 ID(관광공사 contentid 또는 상가업소번호). 여행에 담을 때 사용", example = "126081")
        String sourceId,
        @Schema(description = "장소 이름", example = "송정해수욕장")
        String name,
        @Schema(description = "분류", example = "ATTRACTION")
        PlaceCategory category,
        @Schema(description = "주소. 출처에 없으면 null", example = "부산광역시 해운대구 송정해변로 62", types = {"string", "null"})
        String address,
        @Schema(description = "위도(WGS84)", example = "35.1786")
        BigDecimal latitude,
        @Schema(description = "경도(WGS84)", example = "129.1997")
        BigDecimal longitude,
        @Schema(description = "작은 사진 URL. 사진이 없으면 null", example = "https://example.com/thumbnail.jpg", types = {"string", "null"})
        String thumbnailUrl) {

    public static PlaceSearchItemResponse from(PlaceSearchItem item) {
        return new PlaceSearchItemResponse(item.source(), item.sourceId(), item.name(), item.category(),
                item.address(), item.latitude(), item.longitude(), item.thumbnailUrl());
    }
}
