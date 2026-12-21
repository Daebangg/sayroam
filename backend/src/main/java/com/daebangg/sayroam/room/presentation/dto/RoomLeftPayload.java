package com.daebangg.sayroam.room.presentation.dto;

import com.daebangg.sayroam.global.websocket.EventPayload;

public record RoomLeftPayload(Long roomId) implements EventPayload {
}
