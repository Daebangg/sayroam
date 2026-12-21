package com.daebangg.sayroam.place.presentation.dto;

import com.daebangg.sayroam.global.validation.InputText;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StoreSearchRequest(
        @Schema(description = "검색어. 앞뒤 공백 제거 후 1~100자. 한 글자 단어는 무시함", example = "성수동 카페",
                maxLength = MAX_QUERY_LENGTH)
        @NotBlank
        @Size(max = MAX_QUERY_LENGTH)
        String query,
        @Schema(description = "여행의 여행지 ID. 이 여행지 안의 가게를 먼저 보여 줌", example = "1")
        @NotNull
        Long destinationId) {

    public static final int MAX_QUERY_LENGTH = 100;

    // 공백을 지운 뒤의 검색어로 @NotBlank·@Size를 검증하도록 바인딩할 때 정리한다.
    public StoreSearchRequest {
        query = InputText.trim(query);
    }
}
