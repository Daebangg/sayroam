package com.daebangg.sayroam.place.presentation.api;

import com.daebangg.sayroam.place.presentation.dto.StoreSearchRequest;
import com.daebangg.sayroam.place.presentation.dto.StoreSearchResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;

@Tag(name = "Place")
public interface StoreApi {
    @Operation(operationId = "searchStores", summary = "동네 음식점·카페 키워드 검색",
            description = "로그인한 회원이 여행에 담을 음식점·카페를 이름·지역·업종으로 검색합니다. 검색어의 모든 단어가 들어 있는 가게만 찾고, "
                    + "여행지 안의 가게를 먼저, 밖의 가게를 뒤에 최대 10개 보여 줍니다. 담을 때는 source를 STORE로 보냅니다.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "검색 결과. 결과가 없으면 빈 배열"),
            @ApiResponse(responseCode = "400", ref = "#/components/responses/StoreSearchBadRequest"),
            @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized"),
            @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
    })
    ResponseEntity<StoreSearchResponse> search(@ParameterObject StoreSearchRequest request);
}
