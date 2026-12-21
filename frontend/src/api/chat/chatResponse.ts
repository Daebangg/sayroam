import { ApiError } from "../apiError.ts";
import type { components } from "../generated/schema.ts";

export type ChatMessage = components["schemas"]["ChatMessageResponse"];
export type RoomMember = components["schemas"]["RoomMemberProfileResponse"];

const memberStatuses = new Set(["JOINED", "LEFT", "KICKED"]);

function record(value: unknown): value is Record<string, unknown> {
    return typeof value === "object" && value !== null && !Array.isArray(value);
}

function id(value: unknown): value is number {
    return typeof value === "number" && Number.isSafeInteger(value) && value >= 1;
}

function text(value: unknown): value is string {
    return typeof value === "string";
}

function chatMessage(value: unknown): value is ChatMessage {
    return (
        record(value) &&
        id(value.messageId) &&
        id(value.roomId) &&
        (value.senderId === null || id(value.senderId)) &&
        (value.clientMessageId === null || text(value.clientMessageId)) &&
        text(value.content) &&
        text(value.createdAt) &&
        Number.isFinite(Date.parse(value.createdAt))
    );
}

type RoomSummary = components["schemas"]["RoomSummaryResponse"];

function roomSummary(value: unknown): value is RoomSummary {
    return (
        record(value) &&
        id(value.roomId) &&
        count(value.unreadCount) &&
        (value.roomStatus === "ACTIVE" || value.roomStatus === "CLOSED") &&
        (value.roomType === "COMPANION" || value.roomType === "TRIP") &&
        (value.tripTitle === null || text(value.tripTitle)) &&
        (value.companionNickname === null || text(value.companionNickname)) &&
        (value.companionProfileImageUrl === null || text(value.companionProfileImageUrl)) &&
        (value.lastMessage === null || text(value.lastMessage)) &&
        (value.lastMessageAt === null ||
            (text(value.lastMessageAt) && Number.isFinite(Date.parse(value.lastMessageAt))))
    );
}

export function validateRoomList(
    value: unknown,
    status: number,
): components["schemas"]["RoomListResponse"] {
    if (!record(value) || !Array.isArray(value.rooms) || !value.rooms.every(roomSummary))
        throw new ApiError("invalid-response", { status });
    return { rooms: value.rooms };
}

function roomMember(value: unknown): value is RoomMember {
    return (
        record(value) &&
        id(value.userId) &&
        text(value.nickname) &&
        (value.profileImageUrl === null || text(value.profileImageUrl)) &&
        text(value.status) &&
        memberStatuses.has(value.status)
    );
}

export function validateChatMessage(value: unknown, status: number): ChatMessage {
    if (!chatMessage(value)) throw new ApiError("invalid-response", { status });
    return value;
}

export function validateChatMessages(value: unknown, status: number): ChatMessage[] {
    if (!Array.isArray(value) || !value.every(chatMessage))
        throw new ApiError("invalid-response", { status });
    return value;
}

export function validateChatMessageSummary(
    value: unknown,
    status: number,
): components["schemas"]["ChatMessageSummaryResponse"] {
    if (!record(value) || !count(value.unreadCount) || !count(value.lastMessageId))
        throw new ApiError("invalid-response", { status });
    return { unreadCount: value.unreadCount, lastMessageId: value.lastMessageId };
}

function count(value: unknown): value is number {
    return typeof value === "number" && Number.isSafeInteger(value) && value >= 0;
}

export function validateRoomMembers(
    value: unknown,
    status: number,
): components["schemas"]["RoomMemberListResponse"] {
    if (!record(value) || !Array.isArray(value.members) || !value.members.every(roomMember))
        throw new ApiError("invalid-response", { status });
    return { members: value.members };
}

/** 개인 이벤트 큐(/user/queue/events)로 받은 이벤트. payload의 roomId로 화면에 나눠 준다. */
export type UserEvent =
    | { type: "MESSAGE_CREATED"; message: ChatMessage }
    | { type: "MEMBER_CHANGED"; roomId: number }
    | { type: "ROOM_LEFT"; roomId: number };

/**
 * 모르는 type은 새로 추가된 이벤트이므로 버린다. 형식이 맞지 않는 이벤트도 버리고 다음 이어 받기에서 다시 받는다.
 */
export function parseUserEvent(body: string): UserEvent | null {
    const value = parseJson(body);
    if (!record(value) || !record(value.payload)) return null;
    const payload = value.payload;
    switch (value.type) {
        case "MESSAGE_CREATED":
            return chatMessage(payload) ? { type: "MESSAGE_CREATED", message: payload } : null;
        case "MEMBER_CHANGED":
        case "ROOM_LEFT":
            return id(payload.roomId) ? { type: value.type, roomId: payload.roomId } : null;
        default:
            return null;
    }
}

function parseJson(body: string): unknown {
    try {
        return JSON.parse(body);
    } catch {
        return null;
    }
}
