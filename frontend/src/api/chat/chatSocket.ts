import type { IMessage } from "@stomp/stompjs";
import {
    addRealtimeListener,
    isRealtimeConnected,
    subscribeRealtime,
} from "../realtime/realtimeSocket.ts";
import { parseUserEvent, type ChatMessage, type UserEvent } from "./chatResponse.ts";

type ChatSocketHandlers = {
    /** 서버가 이벤트 큐 구독 등록을 확인했다. 다시 연결될 때마다 불리므로 그 사이 놓친 내용을 여기서 이어 받는다. */
    onConnected: () => void;
    onDisconnected: () => void;
    /** 이 방에 저장된 메시지. 같은 메시지가 REST 조회와 함께 올 수 있다. */
    onMessage: (message: ChatMessage) => void;
    /** 참여·나감·프로필 변경·탈퇴로 멤버 명단이 바뀌었다. 내용은 없으므로 명단을 다시 받는다. */
    onMembersChanged: () => void;
    /** 더 받지 않는다. left는 이 방에서 나갔을 때, stopped는 로그인이 풀렸거나 연결이 거절됐을 때다. */
    onClosed: (reason: ChatCloseReason) => void;
};

export type ChatCloseReason = "left" | "stopped";

export type ChatSocket = {
    close: () => void;
};

type RoomEntry = { roomId: number; handlers: ChatSocketHandlers };

const EVENT_QUEUE = "/user/queue/events";

const entries = new Set<RoomEntry>();
let listening = false;
// 이번 연결에서 이벤트 큐 구독 등록이 확인됐는지. 확인 전에 조회하면 그 사이 이벤트를 놓칠 수 있다.
let ready = false;
let pendingReceipt: string | null = null;

/**
 * 연결마다 개인 이벤트 큐 하나만 구독하고, 받은 이벤트를 방 ID로 열린 방에 나눠 준다.
 * 연결을 시작하기 전에 등록해 연결 직후 구독한다. 이미 연결돼 있으면 바로 구독한다.
 */
export function listenChatEvents(): void {
    if (listening) return;
    listening = true;
    if (isRealtimeConnected()) subscribeEvents();
    addRealtimeListener({
        onConnected: subscribeEvents,
        onDisconnected: () => {
            ready = false;
            pendingReceipt = null;
            entries.forEach((entry) => entry.handlers.onDisconnected());
        },
        // 허용되지 않은 구독은 클라이언트 오류라 다시 연결해도 같으므로 모든 방을 멈춘다.
        onRejected: (code) => {
            if (code === "ACCESS_DENIED")
                [...entries].forEach((entry) => closeRoom(entry, "stopped"));
        },
        onStopped: () => {
            ready = false;
            pendingReceipt = null;
            [...entries].forEach((entry) => closeRoom(entry, "stopped"));
        },
    });
}

// 서버가 등록을 마쳤다고 RECEIPT로 알려 준 뒤에 화면을 조회해야 그 사이 변화를 놓치지 않는다.
function subscribeEvents(): void {
    const receipt = crypto.randomUUID();
    const subscription = subscribeRealtime(
        EVENT_QUEUE,
        (frame: IMessage) => {
            const event = parseUserEvent(frame.body);
            if (event) dispatch(event);
        },
        {
            id: receipt,
            onReceived: () => {
                if (pendingReceipt !== receipt) return;
                pendingReceipt = null;
                ready = true;
                entries.forEach((entry) => entry.handlers.onConnected());
            },
        },
    );
    if (subscription) pendingReceipt = receipt;
}

function dispatch(event: UserEvent): void {
    switch (event.type) {
        case "MESSAGE_CREATED":
            forRoom(event.message.roomId, (entry) => entry.handlers.onMessage(event.message));
            return;
        case "MEMBER_CHANGED":
            forRoom(event.roomId, (entry) => entry.handlers.onMembersChanged());
            return;
        case "ROOM_LEFT":
            // 다른 탭·기기에서 나간 방. 이미 닫혔으면 아무것도 하지 않는다.
            forRoom(event.roomId, (entry) => closeRoom(entry, "left"));
            return;
    }
}

function forRoom(roomId: number, action: (entry: RoomEntry) => void): void {
    [...entries].filter((entry) => entry.roomId === roomId).forEach(action);
}

function closeRoom(entry: RoomEntry, reason: ChatCloseReason): void {
    if (!entries.delete(entry)) return;
    entry.handlers.onClosed(reason);
}

/**
 * 앱 공용 연결 위에서 이 방의 이벤트를 받는다. 구독은 바꾸지 않고 받을 방만 등록한다.
 * 이미 구독이 확인된 연결이면 바로 onConnected를 불러 화면을 조회하게 한다. 메시지 전송은 HTTP로 한다.
 */
export function openChatSocket(roomId: number, handlers: ChatSocketHandlers): ChatSocket {
    listenChatEvents();
    const entry: RoomEntry = { roomId, handlers };
    entries.add(entry);
    if (ready)
        queueMicrotask(() => {
            if (entries.has(entry)) handlers.onConnected();
        });

    return {
        close() {
            entries.delete(entry);
        },
    };
}
