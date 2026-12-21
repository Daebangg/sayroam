package com.daebangg.sayroam.room.presentation.api;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.room.presentation.dto.RoomListResponse;
import com.daebangg.sayroam.room.presentation.dto.RoomMemberListResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@Tag(name = "Room")
public interface RoomApi {
    @Operation(operationId = "listMyRooms", summary = "참여 중인 채팅방 목록 조회",
            description = """
                    현재 참여 중인 여행·롬 메이트 방을 최근 메시지순으로 조회합니다.
                    종료된 방도 목록에 포함하며 roomStatus로 메시지 전송 가능 여부를 구분합니다.
                    현재 참여 시점부터 볼 수 있는 메시지만 반영하며 읽은 위치를 변경하지 않습니다.
                    보이는 메시지가 없는 방은 목록 뒤에 최근 참여순으로 표시합니다.
                    """,
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "참여 중인 방이 없으면 rooms는 빈 배열"),
            @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized"),
            @ApiResponse(responseCode = "503", ref = "#/components/responses/AuthenticationUnavailable"),
            @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
    })
    ResponseEntity<RoomListResponse> findMyRooms(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedAccount account);

    @Operation(summary = "방 멤버 목록 조회",
            description = """
                    방에 참여 중인 회원이 멤버의 닉네임·프로필 이미지·참여 상태를 조회합니다.
                    나간 멤버도 포함하므로 지난 메시지의 senderId로 보낸 사람을 찾을 수 있습니다.
                    """,
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공"),
            @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized"),
            @ApiResponse(responseCode = "403", ref = "#/components/responses/RoomAccessDenied"),
            @ApiResponse(responseCode = "503", ref = "#/components/responses/AuthenticationUnavailable"),
            @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
    })
    ResponseEntity<RoomMemberListResponse> findMembers(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedAccount account,
            @Parameter(description = "방 ID", example = "7") Long roomId);

    @Operation(summary = "채팅방 나가기",
            description = "참여 중인 방에서 나갑니다. 멤버 기록은 정산을 위해 남고, 유효한 초대 코드로 다시 참여할 수 있습니다. "
                    + "나간 뒤로는 이 방의 실시간 이벤트를 받지 않고, 같은 회원의 다른 화면으로 ROOM_LEFT 이벤트가 전달됩니다.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "나가기 완료"),
            @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized"),
            @ApiResponse(responseCode = "403", ref = "#/components/responses/RoomAccessDenied"),
            @ApiResponse(responseCode = "503", ref = "#/components/responses/AuthenticationUnavailable"),
            @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
    })
    ResponseEntity<Void> leave(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedAccount account,
            @Parameter(description = "방 ID", example = "7") Long roomId);
}
