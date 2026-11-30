package com.daebangg.sayroam.global.websocket;

public enum EventType {
    // 메시지
    MESSAGE_CREATED,

    // 나에 대한 것 (MEMBER 없음)
    ROOM_LEFT,

    // 다른 멤버에 대한 것 (MEMBER 있음)
    MEMBER_CHANGED,


}
