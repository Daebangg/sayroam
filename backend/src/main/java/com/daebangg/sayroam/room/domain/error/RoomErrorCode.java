package com.daebangg.sayroam.room.domain.error;

import com.daebangg.sayroam.global.exception.ErrorCode;
import com.daebangg.sayroam.global.exception.ErrorType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RoomErrorCode implements ErrorCode {
    ROOM_NOT_FOUND(ErrorType.NOT_FOUND, "ROOM_NOT_FOUND", "Room does not exist"),
    ROOM_ACCESS_DENIED(ErrorType.FORBIDDEN, "ROOM_ACCESS_DENIED", "Room access is denied"),
    ROOM_CLOSED(ErrorType.CONFLICT, "ROOM_CLOSED", "Cannot send messages to a closed room");

    private final ErrorType type;
    private final String code;
    private final String message;
}
