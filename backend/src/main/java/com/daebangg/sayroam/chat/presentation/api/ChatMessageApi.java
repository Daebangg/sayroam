package com.daebangg.sayroam.chat.presentation.api;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.chat.presentation.dto.ChatMessageRequest;
import com.daebangg.sayroam.chat.presentation.dto.ChatMessageResponse;
import com.daebangg.sayroam.chat.presentation.dto.ChatMessageSummaryResponse;
import com.daebangg.sayroam.chat.presentation.dto.ReadPositionRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.util.List;

@Tag(name = "Chat")
public interface ChatMessageApi {
    @Operation(operationId = "sendChatMessage", summary = "메시지 전송",
            description = """
                    참여 중인 방에 메시지를 저장합니다. 저장되면 방에 참여 중인 회원(보낸 회원 포함)의
                    실시간 채널로 MESSAGE_CREATED 이벤트가 전달됩니다.
                    clientMessageId는 클라이언트가 만든 UUID로, 같은 값으로 다시 보내면 새로 저장하지 않고
                    저장된 메시지를 같은 201로 돌려줍니다. 응답을 받지 못했으면 같은 clientMessageId로 재시도합니다.
                    """,
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "저장 성공 또는 이미 저장된 메시지"),
            @ApiResponse(responseCode = "400", ref = "#/components/responses/ChatMessageBadRequest"),
            @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized"),
            @ApiResponse(responseCode = "403", ref = "#/components/responses/RoomAccessDenied"),
            @ApiResponse(responseCode = "409", ref = "#/components/responses/RoomClosed"),
            @ApiResponse(responseCode = "503", ref = "#/components/responses/AuthenticationUnavailable"),
            @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
    })
    ResponseEntity<ChatMessageResponse> send(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedAccount account,
            @Parameter(description = "방 ID", example = "7") Long roomId,
            ChatMessageRequest request);

    @Operation(summary = "놓친 메시지 조회",
            description = """
                    afterId 이후 메시지를 ID 오름차순으로 조회합니다. 입장 이후 메시지만 조회됩니다.
                    응답 개수가 size와 같으면 마지막 messageId를 afterId로 다시 요청합니다.
                    """,
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공. 메시지가 없으면 빈 배열"),
            @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest"),
            @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized"),
            @ApiResponse(responseCode = "403", ref = "#/components/responses/RoomAccessDenied"),
            @ApiResponse(responseCode = "503", ref = "#/components/responses/AuthenticationUnavailable"),
            @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
    })
    ResponseEntity<List<ChatMessageResponse>> findAfter(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedAccount account,
            @Parameter(description = "방 ID", example = "7") Long roomId,
            @Parameter(description = "마지막으로 받은 메시지 ID. 생략하면 처음부터 조회",
                    schema = @Schema(type = "integer", format = "int64", defaultValue = "0", example = "100")) Long afterId,
            @Parameter(description = "한 번에 조회할 최대 개수",
                    schema = @Schema(type = "integer", format = "int32", minimum = "1", maximum = "100", defaultValue = "100"))
            @Min(1) @Max(100) int size);

    @Operation(operationId = "advanceLastRead", summary = "읽은 위치 기록",
            description = """
                    참여 중인 방에서 마지막으로 본 메시지 ID를 기록합니다. 안 읽은 메시지 개수는 이 위치 이후로 셉니다.
                    그 방에 있는 메시지만 기록할 수 있습니다. 지금 읽은 위치보다 앞선 값은 무시하므로
                    늦게 도착한 요청이나 다른 기기의 요청이 위치를 되돌리지 않습니다. 같은 요청을 반복해도 204입니다.
                    """,
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "기록 완료"),
            @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest"),
            @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized"),
            @ApiResponse(responseCode = "403", ref = "#/components/responses/RoomAccessDenied"),
            @ApiResponse(responseCode = "404", ref = "#/components/responses/ChatMessageNotFound"),
            @ApiResponse(responseCode = "503", ref = "#/components/responses/AuthenticationUnavailable"),
            @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
    })
    ResponseEntity<Void> advanceLastRead(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedAccount account,
            @Parameter(description = "방 ID", example = "7") Long roomId,
            @Valid ReadPositionRequest request);

    @Operation(operationId = "getChatMessageSummary", summary = "채팅 메시지 요약 조회",
            description = """
                    참여 중인 방에서 읽은 위치 이후 다른 회원이 보낸 메시지 개수를 조회합니다.
                    입장 전 메시지와 내가 보낸 메시지는 세지 않습니다. 읽은 위치를 기록한 적이 없으면 입장 후 메시지를 모두 셉니다.
                    """,
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공"),
            @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized"),
            @ApiResponse(responseCode = "403", ref = "#/components/responses/RoomAccessDenied"),
            @ApiResponse(responseCode = "503", ref = "#/components/responses/AuthenticationUnavailable"),
            @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
    })
    ResponseEntity<ChatMessageSummaryResponse> getSummary(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedAccount account,
            @Parameter(description = "방 ID", example = "7") Long roomId);
}

