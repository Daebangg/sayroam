package com.daebangg.sayroam.global.websocket;

// 이름이 곧 클라이언트와의 계약 값이다. 바꾸거나 지우면 계약 변경으로 다룬다.
public enum EventType {
    // 방에 새 메시지가 저장됐다. 그 방에 참여 중인 회원이 받는다.
    MESSAGE_CREATED,
    // 방 명단이 바뀌었다. 그 방에 참여 중인 회원이 받고, 명단을 다시 조회한다.
    MEMBER_CHANGED,
    // 내가 방을 나갔다. 나간 회원 본인의 다른 화면이 받는다.
    ROOM_LEFT
}
