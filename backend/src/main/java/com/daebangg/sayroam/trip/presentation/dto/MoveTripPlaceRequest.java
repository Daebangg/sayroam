package com.daebangg.sayroam.trip.presentation.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(requiredProperties = {"day", "order"})
public record MoveTripPlaceRequest(
        // 빠뜨린 요청이 일차 미정으로 옮기는 요청으로 처리되지 않게 한다
        @JsonProperty(required = true)
        @Schema(description = "놓을 일차. 1부터 여행의 마지막 날까지. 일차 미정은 null로 보내며 생략할 수 없음", example = "2",
                minimum = "1", types = {"integer", "null"})
        @Min(1)
        Integer day,
        @Schema(description = "놓을 일차에서의 순서. 1부터 시작하며 장소 수보다 크면 마지막", example = "1", minimum = "1")
        @NotNull
        @Min(1)
        Integer order) {
}
