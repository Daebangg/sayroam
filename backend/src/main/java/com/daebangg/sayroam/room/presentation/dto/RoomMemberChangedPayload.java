package com.daebangg.sayroam.room.presentation.dto;

import com.daebangg.sayroam.global.websocket.EventPayload;

public record RoomMemberChangedPayload(Long roomId) implements EventPayload {
}
