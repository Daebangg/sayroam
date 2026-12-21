package com.daebangg.sayroam.room.application.dto;

import com.daebangg.sayroam.room.domain.RoomStatus;
import com.daebangg.sayroam.room.domain.RoomType;
import org.jspecify.annotations.Nullable;

import java.time.LocalDateTime;

public record RoomSummaryResult(Long roomId, RoomType roomType, RoomStatus roomStatus,
                                @Nullable String tripTitle,
                                @Nullable String companionNickname, @Nullable String companionProfileImageUrl,
                                @Nullable String lastMessage, @Nullable LocalDateTime lastMessageAt, long unreadCount) {
}
