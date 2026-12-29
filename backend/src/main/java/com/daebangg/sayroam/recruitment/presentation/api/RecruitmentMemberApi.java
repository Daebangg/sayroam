package com.daebangg.sayroam.recruitment.presentation.api;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.recruitment.presentation.dto.RecruitmentMemberListResponse;
import com.daebangg.sayroam.recruitment.presentation.dto.RecruitmentProfileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

import java.util.List;

@Tag(name = "RecruitmentMember")
@SecurityRequirement(name = "bearerAuth")
public interface RecruitmentMemberApi {
    @Operation(operationId = "listRecruitmentMembers", summary = "모집 멤버 관리 명단 조회",
            description = "방장만 각 멤버와 연결된 채팅방 ID를 포함한 명단을 볼 수 있습니다.")
    @ApiResponse(responseCode = "200", description = "관리용 멤버 명단")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", description = "모집글 없음")
    ResponseEntity<RecruitmentMemberListResponse> findMembers(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @Parameter(description = "모집글 ID") long recruitmentId);

    @Operation(operationId = "listRecruitmentMemberProfiles", summary = "모집 멤버 공개 프로필 조회",
            description = "수락된 멤버에게 방장과 동행의 공개 프로필만 제공합니다.")
    @ApiResponse(responseCode = "200", description = "공개 프로필 목록")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", description = "모집글 없음")
    ResponseEntity<List<RecruitmentProfileResponse>> findProfiles(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @Parameter(description = "모집글 ID") long recruitmentId);

    @Operation(operationId = "leaveRecruitment", summary = "모집 참여 취소",
            description = "여행 확정 전 본인이 참여를 취소하면 방장에게 알립니다. 같은 글에 다시 신청할 수 있습니다.")
    @ApiResponse(responseCode = "204", description = "참여 취소 완료")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", description = "모집글 없음")
    @ApiResponse(responseCode = "409", description = "확정 후에는 여행에서 나가야 함")
    ResponseEntity<Void> leave(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @Parameter(description = "모집글 ID") long recruitmentId);

    @Operation(operationId = "removeRecruitmentMember", summary = "모집 멤버 내보내기",
            description = "여행 확정 전 방장이 멤버를 내보내면 해당 멤버에게 알리고 같은 글에 다시 신청할 수 없게 합니다.")
    @ApiResponse(responseCode = "204", description = "멤버 내보내기 완료")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", description = "모집글 또는 멤버 없음")
    @ApiResponse(responseCode = "409", description = "여행 확정 후에는 멤버 변경 불가")
    ResponseEntity<Void> kick(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @Parameter(description = "모집글 ID") long recruitmentId,
            @Parameter(description = "내보낼 멤버의 회원 ID") long memberUserId);
}
