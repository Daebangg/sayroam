import { createContext, useState } from "react";
import { roomPreviews, type PreviewRoom } from "@/data/preview";
import {
    cancelledCompanionRoom,
    otherCompanionRooms,
    previewCompanionRoom,
} from "@/data/previewCompanion";
import type { Candidate, MatchingRegistration } from "./matching.types";
import type { ChatMessage } from "./chat.types";

export type PreviewChatRoom = {
    roomId: number;
    messages: ChatMessage[];
    unread: number;
    closed?: boolean;
} & (
    | { searchId: number; mate: Candidate; destination?: string; trip?: never }
    | { trip: PreviewRoom; mate?: never }
);

type PreviewChat = {
    searches: MatchingRegistration[] | undefined;
    setSearches: (posts: MatchingRegistration[]) => void;
    rejectedRequests: ReadonlySet<string>;
    sentPairs: ReadonlySet<string>;
    rejectRequest: (postId: number, requestId: number) => void;
    sendRequest: (postId: number, candidateId: number) => void;
    rooms: PreviewChatRoom[];
    current: PreviewChatRoom | undefined;
    cancelMatch: (searchId: number) => void;
    create: (searchId: number, candidate: Candidate) => void;
    open: (roomId: number) => void;
    showList: () => void;
    openList: () => void;
    send: (content: string) => void;
};

export const PreviewChatContext = createContext<PreviewChat | null>(null);

// 재모집 후에도 이전 대화를 보존하기 위해 채팅방 ID와 모집 ID를 분리한다.
export function usePreviewChat(setOpen: (open: boolean) => void): PreviewChat {
    // 화면을 이동해도 모집과 채팅방이 같은 시점의 확정 상태를 유지한다.
    const [searches, setSearches] = useState<MatchingRegistration[]>();
    const [rejectedRequests, setRejectedRequests] = useState(() => new Set<string>());
    const [sentPairs, setSentPairs] = useState(() => new Set<string>());
    const [rooms, setRooms] = useState<PreviewChatRoom[]>(() => [
        previewCompanionRoom,
        cancelledCompanionRoom,
        ...otherCompanionRooms,
        ...roomPreviews.map((trip, index) => ({
            roomId: -(index + 1),
            trip,
            unread: trip.unread,
            messages: [],
        })),
    ]);
    const [selected, select] = useState<number>();
    const current = rooms.find((room) => room.roomId === selected);
    function open(roomId: number) {
        select(roomId);
        setRooms((previous) =>
            previous.map((room) =>
                room.roomId === roomId && room.unread ? { ...room, unread: 0 } : room,
            ),
        );

        setOpen(true);
    }
    return {
        searches,
        setSearches,
        rejectedRequests,
        sentPairs,
        rejectRequest(postId, requestId) {
            setRejectedRequests((previous) => new Set(previous).add(`${postId}:${requestId}`));
        },
        sendRequest(postId, candidateId) {
            setSentPairs((previous) => new Set(previous).add(`${postId}:${candidateId}`));
        },
        rooms,
        current,
        open,
        showList: () => select(undefined),
        openList() {
            select(undefined);
            setOpen(true);
        },
        cancelMatch(searchId) {
            setRooms((previous) =>
                previous.map((room) =>
                    room.mate && room.searchId === searchId && !room.closed
                        ? {
                              ...room,
                              closed: true,
                              mate: { ...room.mate, requestStatus: "CANCELLED" as const },
                          }
                        : room,
                ),
            );
        },
        create(searchId, mate) {
            const active = rooms.find(
                (room) => room.mate && room.searchId === searchId && !room.closed,
            );
            if (active) return open(active.roomId);
            const roomId = Math.max(...rooms.map((room) => room.roomId)) + 1;
            setRooms((previous) => [
                { roomId, searchId, mate, unread: 0, messages: [] },
                ...previous,
            ]);
            open(roomId);
        },
        send(content) {
            if (!current) return;
            const createdAt = new Date().toISOString();
            setRooms((previous) => {
                const room = previous.find((item) => item.roomId === current.roomId);
                if (!room || room.closed) return previous;
                const message: ChatMessage = {
                    roomId: room.roomId,
                    messageId: room.messages.length + 1,
                    senderId: 1,
                    clientMessageId: null,
                    createdAt,
                    content,
                };
                return [
                    { ...room, messages: [...room.messages, message] },
                    ...previous.filter((item) => item !== room),
                ];
            });
        },
    };
}
