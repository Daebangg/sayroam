package com.daebangg.sayroam.place.presentation.dto;

import com.daebangg.sayroam.place.application.dto.PlaceSearchItem;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(requiredProperties = "stores")
public record StoreSearchResponse(
        @Schema(description = "검색된 가게. 여행지 안의 가게가 먼저 나오며 최대 10개")
        List<PlaceSearchItemResponse> stores) {

    public static StoreSearchResponse from(List<PlaceSearchItem> items) {
        return new StoreSearchResponse(items.stream()
                .map(PlaceSearchItemResponse::from)
                .toList());
    }
}
