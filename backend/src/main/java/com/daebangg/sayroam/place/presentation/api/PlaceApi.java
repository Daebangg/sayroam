package com.daebangg.sayroam.place.presentation.api;

import com.daebangg.sayroam.place.presentation.dto.PlaceSearchRequest;
import com.daebangg.sayroam.place.presentation.dto.PlaceSearchResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;

@Tag(name = "Place")
public interface PlaceApi {
    @Operation(operationId = "searchPlaces", summary = "장소 키워드 검색",
            description = "로그인한 회원이 여행에 담을 장소를 최대 5개 찾습니다. 지도 중심에서 찾고, 지역을 말하면 그 지역에서 찾습니다. "
                    + "이름이 비슷할수록, 유명한 관광지일수록, 가까울수록 먼저 보여 줍니다.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "검색 결과. 결과가 없으면 빈 배열"),
            @ApiResponse(responseCode = "400", ref = "#/components/responses/PlaceSearchBadRequest"),
            @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized"),
            @ApiResponse(responseCode = "503", ref = "#/components/responses/AuthenticationUnavailable"),
            @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
    })
    ResponseEntity<PlaceSearchResponse> search(@ParameterObject PlaceSearchRequest request);
}
