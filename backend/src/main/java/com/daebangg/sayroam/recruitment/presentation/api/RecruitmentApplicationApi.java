package com.daebangg.sayroam.recruitment.presentation.api;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.recruitment.presentation.dto.RecruitmentApplicationResponse;
import com.daebangg.sayroam.recruitment.presentation.dto.RespondRecruitmentApplicationRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

import java.util.List;

@Tag(name = "RecruitmentApplication")
@SecurityRequirement(name = "bearerAuth")
public interface RecruitmentApplicationApi {
    @Operation(operationId = "applyForRecruitment", summary = "채팅방에서 참여 신청",
            description = "모집글 ID와 로그인한 회원으로 기존 1:1 채팅방을 찾습니다. 해당 방에 참여 중인 문의자만 신청할 수 있습니다.")
    @ApiResponse(responseCode = "201", description = "신청 완료")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", description = "해당 모집글의 채팅방에 참여 중인 문의자가 아니거나 모집에서 내보낸 회원")
    @ApiResponse(responseCode = "404", description = "모집글 없음")
    @ApiResponse(responseCode = "409", description = "중복 신청 또는 신청할 수 없는 상태")
    ResponseEntity<RecruitmentApplicationResponse> apply(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @Parameter(description = "모집글 ID") long recruitmentId);

    @Operation(operationId = "withdrawRecruitmentApplication", summary = "참여 신청 철회",
            description = "신청자 본인이 방장의 응답 전까지 신청을 철회합니다.")
    @ApiResponse(responseCode = "200", description = "철회한 신청")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "404", description = "참여 신청 없음 또는 조회 권한 없음")
    @ApiResponse(responseCode = "409", description = "대기 중인 신청이 아님")
    ResponseEntity<RecruitmentApplicationResponse> withdraw(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @Parameter(description = "참여 신청 ID") long applicationId);

    @Operation(operationId = "respondToRecruitmentApplication", summary = "참여 신청 수락·거절",
            description = "방장의 결정을 신청자에게 알립니다. 수락하면 모집 멤버로 추가하고 정원이 차면 모집을 마감합니다.")
    @ApiResponse(responseCode = "200", description = "처리된 신청")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", description = "참여 신청 없음 또는 조회 권한 없음")
    @ApiResponse(responseCode = "409", description = "이미 처리된 신청 또는 모집 상태나 정원에 따른 제한")
    ResponseEntity<RecruitmentApplicationResponse> respond(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @Parameter(description = "참여 신청 ID") long applicationId,
            RespondRecruitmentApplicationRequest request);

    @Operation(operationId = "getRecruitmentApplication", summary = "참여 신청 상세 조회",
            description = "신청자와 방장만 조회할 수 있습니다.")
    @ApiResponse(responseCode = "200", description = "신청 상세")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "404", description = "참여 신청 없음 또는 조회 권한 없음")
    ResponseEntity<RecruitmentApplicationResponse> find(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @Parameter(description = "참여 신청 ID") long applicationId);

    @Operation(operationId = "listReceivedRecruitmentApplications", summary = "모집글별 받은 신청 조회",
            description = "해당 모집글의 방장만 조회할 수 있습니다.")
    @ApiResponse(responseCode = "200", description = "받은 신청 목록")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", description = "모집글 없음")
    ResponseEntity<List<RecruitmentApplicationResponse>> findReceived(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @Parameter(description = "모집글 ID") long recruitmentId);

    @Operation(operationId = "listMyRecruitmentApplications", summary = "내가 보낸 참여 신청 조회")
    @ApiResponse(responseCode = "200", description = "보낸 신청 목록")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    ResponseEntity<List<RecruitmentApplicationResponse>> findMine(
            @Parameter(hidden = true) AuthenticatedAccount account);
}
