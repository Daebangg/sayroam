package com.daebangg.sayroam.recruitment.presentation.api;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.recruitment.presentation.dto.ChangeRecruitmentStatusRequest;
import com.daebangg.sayroam.recruitment.presentation.dto.ConfirmRecruitmentResponse;
import com.daebangg.sayroam.recruitment.presentation.dto.FindRecruitmentsRequest;
import com.daebangg.sayroam.recruitment.presentation.dto.RecruitmentDetailResponse;
import com.daebangg.sayroam.recruitment.presentation.dto.RecruitmentListResponse;
import com.daebangg.sayroam.recruitment.presentation.dto.SaveRecruitmentRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.jspecify.annotations.Nullable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;

@Tag(name = "Recruitment")
public interface RecruitmentApi {
    @SecurityRequirement(name = "bearerAuth")
    @Operation(operationId = "createRecruitment", summary = "동행 모집글 작성",
            description = "프로필의 여행 스타일을 기본으로 사용하며 이 모집글에만 적용할 스타일을 지정할 수 있습니다.")
    @ApiResponse(responseCode = "201", description = "작성된 모집글")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    ResponseEntity<RecruitmentDetailResponse> create(
            @Parameter(hidden = true) AuthenticatedAccount account,
            SaveRecruitmentRequest request);

    @SecurityRequirement(name = "bearerAuth")
    @Operation(operationId = "updateRecruitment", summary = "동행 모집글 수정",
            description = "여행지나 기간을 변경하면 대기 신청이 취소됩니다. 수락된 멤버가 있으면 여행지와 기간은 변경할 수 없습니다.")
    @ApiResponse(responseCode = "200", description = "수정된 모집글")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "404", description = "모집글 없음 또는 관리 권한 없음")
    @ApiResponse(responseCode = "409", description = "멤버가 있거나 확정되어 변경할 수 없는 조건")
    ResponseEntity<RecruitmentDetailResponse> update(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @Parameter(description = "모집글 ID") long recruitmentId,
            SaveRecruitmentRequest request);

    @SecurityRequirement(name = "bearerAuth")
    @Operation(operationId = "deleteRecruitment", summary = "동행 모집글 삭제")
    @ApiResponse(responseCode = "204", description = "삭제 완료")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "404", description = "모집글 없음 또는 관리 권한 없음")
    @ApiResponse(responseCode = "409", description = "삭제할 수 없는 모집 상태")
    ResponseEntity<Void> delete(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @Parameter(description = "모집글 ID") long recruitmentId);

    @Operation(operationId = "listRecruitments", summary = "전체 모집글 조회",
            description = "내 모집글 없이도 필터로 모집글을 조회합니다. 나이와 성별 조건은 열람을 제한하지 않습니다.")
    @ApiResponse(responseCode = "200", description = "모집글 목록")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    ResponseEntity<RecruitmentListResponse> findAll(
            @ParameterObject FindRecruitmentsRequest request);

    @SecurityRequirement(name = "bearerAuth")
    @Operation(operationId = "listRecommendedRecruitments", summary = "여행 스타일 기반 모집글 추천",
            description = "내 프로필과 모집글에 저장된 여행 스타일을 비교합니다.")
    @ApiResponse(responseCode = "200", description = "추천 모집글 목록")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    ResponseEntity<RecruitmentListResponse> findRecommended(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @ParameterObject FindRecruitmentsRequest request);

    @Operation(operationId = "getRecruitment", summary = "모집글 상세 조회",
            description = "방장 프로필과 모집 조건, 조회자의 참여 상태와 채팅 가능 여부를 제공합니다.")
    @ApiResponse(responseCode = "200", description = "모집글 상세")
    @ApiResponse(responseCode = "404", description = "모집글 없음")
    ResponseEntity<RecruitmentDetailResponse> find(
            @Parameter(hidden = true) @Nullable AuthenticatedAccount account,
            @Parameter(description = "모집글 ID") long recruitmentId);

    @SecurityRequirement(name = "bearerAuth")
    @Operation(operationId = "listMyRecruitments", summary = "내가 작성한 모집글 조회")
    @ApiResponse(responseCode = "200", description = "내 모집글 목록")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    ResponseEntity<RecruitmentListResponse> findMine(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @ParameterObject FindRecruitmentsRequest request);

    @SecurityRequirement(name = "bearerAuth")
    @Operation(operationId = "listJoinedRecruitments", summary = "내가 멤버로 참여한 모집글 조회")
    @ApiResponse(responseCode = "200", description = "참여한 모집글 목록")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    ResponseEntity<RecruitmentListResponse> findJoined(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @ParameterObject FindRecruitmentsRequest request);

    @SecurityRequirement(name = "bearerAuth")
    @Operation(operationId = "changeRecruitmentStatus", summary = "모집 마감·재개",
            description = "방장은 정원이 차기 전에도 마감할 수 있고, 빈자리가 있으면 모집을 재개할 수 있습니다.")
    @ApiResponse(responseCode = "200", description = "상태가 변경된 모집글")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "404", description = "모집글 없음 또는 관리 권한 없음")
    @ApiResponse(responseCode = "409", description = "정원 또는 모집 상태로 인해 변경 불가")
    ResponseEntity<RecruitmentDetailResponse> changeStatus(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @Parameter(description = "모집글 ID") long recruitmentId,
            ChangeRecruitmentStatusRequest request);

    @SecurityRequirement(name = "bearerAuth")
    @Operation(operationId = "confirmRecruitment", summary = "여행 확정",
            description = "방장 외 멤버가 한 명 이상이면 확정할 수 있습니다. 대기 신청을 마감하고 여행지·기간·멤버를 반영한 여행을 생성합니다.")
    @ApiResponse(responseCode = "201", description = "생성된 여행 ID")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "404", description = "모집글 없음 또는 관리 권한 없음")
    @ApiResponse(responseCode = "409", description = "멤버가 없거나 확정할 수 없는 모집 상태")
    ResponseEntity<ConfirmRecruitmentResponse> confirm(
            @Parameter(hidden = true) AuthenticatedAccount account,
            @Parameter(description = "모집글 ID") long recruitmentId);
}
