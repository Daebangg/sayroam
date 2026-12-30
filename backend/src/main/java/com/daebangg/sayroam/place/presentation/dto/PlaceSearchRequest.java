package com.daebangg.sayroam.place.presentation.dto;

import com.daebangg.sayroam.global.validation.InputText;
import com.daebangg.sayroam.place.application.dto.PlaceSearchQuery;
import com.daebangg.sayroam.place.domain.Coordinate;
import com.daebangg.sayroam.place.domain.PlaceKeyword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PlaceSearchRequest(
        @Schema(description = "검색어. 앞뒤 공백 제거 후 1~100자", example = "해운대", maxLength = PlaceKeyword.MAX_LENGTH)
        @NotBlank
        @Size(max = PlaceKeyword.MAX_LENGTH)
        String query,
        @Schema(description = "지도 중심의 위도(WGS84)", example = "35.1587", minimum = "-90", maximum = "90")
        @NotNull
        @DecimalMin("-90")
        @DecimalMax("90")
        @Digits(integer = MAX_INTEGER_DIGITS, fraction = MAX_FRACTION_DIGITS)
        BigDecimal latitude,
        @Schema(description = "지도 중심의 경도(WGS84)", example = "129.1604", minimum = "-180", maximum = "180")
        @NotNull
        @DecimalMin("-180")
        @DecimalMax("180")
        @Digits(integer = MAX_INTEGER_DIGITS, fraction = MAX_FRACTION_DIGITS)
        BigDecimal longitude) {

    // 1E-2000000000처럼 범위 안이지만 자릿수가 지나치게 긴 좌표는 SQL로 풀어 쓸 때 메모리를 고갈시키므로 거부한다.
    private static final int MAX_INTEGER_DIGITS = 3;
    private static final int MAX_FRACTION_DIGITS = 20;

    // 공백을 지운 뒤의 검색어로 @NotBlank·@Size를 검증하도록 바인딩할 때 정리한다.
    public PlaceSearchRequest {
        query = InputText.trim(query);
    }

    public PlaceSearchQuery toQuery() {
        return new PlaceSearchQuery(new PlaceKeyword(query), new Coordinate(latitude, longitude));
    }
}
