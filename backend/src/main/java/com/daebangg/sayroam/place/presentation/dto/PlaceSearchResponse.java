package com.daebangg.sayroam.place.presentation.dto;

import com.daebangg.sayroam.place.application.dto.PlaceSearchItem;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(requiredProperties = "places")
public record PlaceSearchResponse(
        @Schema(description = "검색된 장소")
        List<PlaceSearchItemResponse> places) {

    public static PlaceSearchResponse from(List<PlaceSearchItem> items) {
        return new PlaceSearchResponse(items.stream()
                .map(PlaceSearchItemResponse::from)
                .toList());
    }
}
