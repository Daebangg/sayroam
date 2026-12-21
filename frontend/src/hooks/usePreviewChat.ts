import { createContext, useState } from "react";
import { roomPreviews, type PreviewRoom } from "@/data/preview";
import { previewCompanionRoom } from "@/data/previewCompanion";
import type { Candidate } from "./matching.types";
import type { ChatMessage } from "./chat.types";

export type PreviewChatRoom = {
    roomId: number;
    messages: ChatMessage[];
    unread: number;
} & ({ mate: Candidate; trip?: never } | { trip: PreviewRoom; mate?: never });

type PreviewChat = {
    rooms: PreviewChatRoom[];
    current: PreviewChatRoom | undefined;
    create: (searchId: number, candidate: Candidate) => void;
    open: (roomId: number) => void;
    showList: () => void;
    openList: () => void;
    send: (content: string) => void;
};

export const PreviewChatContext = createContext<PreviewChat | null>(null);

// 목업에서는 모집마다 하나의 방만 만들고 모집 ID를 방 식별자로 사용한다.
export function usePreviewChat(setOpen: (open: boolean) => void): PreviewChat {
    const [rooms, setRooms] = useState<PreviewChatRoom[]>(() => [
        previewCompanionRoom,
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
        rooms,
        current,
        open,
        showList: () => select(undefined),
        openList() {
            select(undefined);
            setOpen(true);
        },
        create(searchId, mate) {
            setRooms((previous) =>
                previous.some((room) => room.roomId === searchId)
                    ? previous
                    : [{ roomId: searchId, mate, unread: 0, messages: [] }, ...previous],
            );
            open(searchId);
        },
        send(content) {
            if (!current) return;
            const createdAt = new Date().toISOString();
            setRooms((previous) => {
                const room = previous.find((item) => item.roomId === current.roomId);
                if (!room) return previous;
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
