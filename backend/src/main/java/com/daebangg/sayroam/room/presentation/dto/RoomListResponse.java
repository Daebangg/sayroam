package com.daebangg.sayroam.room.presentation.dto;

import com.daebangg.sayroam.room.application.dto.RoomSummaryResult;
import com.daebangg.sayroam.room.domain.RoomStatus;
import com.daebangg.sayroam.room.domain.RoomType;
import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

@Schema(requiredProperties = {"rooms"})
public record RoomListResponse(List<RoomSummaryResponse> rooms) {
    public static RoomListResponse from(List<RoomSummaryResult> results) {
        return new RoomListResponse(results.stream().map(RoomSummaryResponse::from).toList());
    }

    @Schema(name = "RoomSummaryResponse", requiredProperties = {"roomId", "roomType", "roomStatus", "tripTitle",
            "companionNickname", "companionProfileImageUrl", "lastMessage", "lastMessageAt", "unreadCount"})
    public record RoomSummaryResponse(
            Long roomId,
            @Schema(enumAsRef = true) RoomType roomType,
            @Schema(enumAsRef = true, description = "ACTIVE는 전송 가능, CLOSED는 기존 대화 조회와 읽음 처리만 가능")
            RoomStatus roomStatus,
            @Schema(description = "여행 이름. 이름이 없거나 동행 방이면 null", types = {"string", "null"})
            @Nullable String tripTitle,
            @Schema(description = "동행 상대 닉네임. 여행 방이면 null", types = {"string", "null"})
            @Nullable String companionNickname,
            @Schema(description = "동행 상대 프로필 사진. 없거나 여행 방이면 null", types = {"string", "null"})
            @Nullable String companionProfileImageUrl,
            @Schema(description = "현재 참여 이후 마지막 메시지. 없으면 null", types = {"string", "null"})
            @Nullable String lastMessage,
            @Schema(description = "마지막 메시지 저장 시각(UTC). 없으면 null", types = {"string", "null"}, format = "date-time")
            @Nullable Instant lastMessageAt,
            @Schema(description = "본인이 읽지 않은 다른 회원의 메시지 수") long unreadCount) {

        static RoomSummaryResponse from(RoomSummaryResult result) {
            return new RoomSummaryResponse(result.roomId(), result.roomType(), result.roomStatus(), result.tripTitle(),
                    result.companionNickname(), result.companionProfileImageUrl(), result.lastMessage(),
                    result.lastMessageAt() == null ? null : result.lastMessageAt().toInstant(ZoneOffset.UTC),
                    result.unreadCount());
        }
    }
}
