package com.daebangg.sayroam.recruitment.presentation.api;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.recruitment.presentation.dto.RecruitmentChatResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "RecruitmentChat")
@SecurityRequirement(name = "bearerAuth")
public interface RecruitmentChatApi {
    @Operation(operationId = "openRecruitmentChat", summary = "모집글에서 1:1 대화 시작",
            description = "같은 모집글에서 대화 중이면 기존 방을 반환합니다. 새 대화는 나이·성별 조건을 확인한 뒤 열고 방장에게 알립니다.")
    @ApiResponse(responseCode = "200", description = "신규 또는 기존 대화방")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", description = "나이·성별 조건 불일치 또는 대화 권한 없음")
    @ApiResponse(responseCode = "404", description = "모집글 없음")
    @ApiResponse(responseCode = "409", description = "대화를 시작할 수 없는 모집 상태")
    ResponseEntity<RecruitmentChatResponse> open(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @Parameter(description = "모집글 ID") long recruitmentId);

    @Operation(operationId = "getRecruitmentChat", summary = "채팅방의 모집 정보 조회",
            description = "대화 당사자에게 모집글과 문의자의 참여 신청 상태를 제공합니다.")
    @ApiResponse(responseCode = "200", description = "모집글과 신청 정보")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", description = "모집 채팅방 없음")
    ResponseEntity<RecruitmentChatResponse> find(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @Parameter(description = "모집 채팅방 ID") long roomId);

    @Operation(operationId = "removeRecruitmentChatGuest", summary = "모집 채팅방에서 상대 내보내기",
            description = "방장이 1:1 대화에서 상대를 내보냅니다. 모집 멤버 자격은 바꾸지 않습니다.")
    @ApiResponse(responseCode = "204", description = "채팅방에서 내보내기 완료")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", description = "모집 채팅방 없음")
    ResponseEntity<Void> kick(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @Parameter(description = "모집 채팅방 ID") long roomId);
}
