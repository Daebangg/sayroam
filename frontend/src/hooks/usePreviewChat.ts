import { createRecruitmentPreview } from "@/data/previewRecruitment";
import { createContext, useState } from "react";
import { useTranslation } from "react-i18next";
import { applicationOutcome } from "@/i18n/recruitment";
import type { Application, Profile } from "./recruitment.types";
import { roomPreviews, type PreviewRoom } from "@/data/preview";
import type { ChatMessage } from "./chat.types";

export type PreviewChatRoom = {
    roomId: number;
    messages: ChatMessage[];
    unread: number;
} & ({ peer: Profile; trip?: never } | { trip: PreviewRoom; peer?: never });

type PreviewChat = {
    recruitment: ReturnType<typeof createRecruitmentPreview>;
    openRecruitment: (roomId: number) => void;
    addApplicationMessage: (application: Application) => void;
    leaveRecruitmentChat: (roomId: number) => void;
    rooms: PreviewChatRoom[];
    current: PreviewChatRoom | undefined;
    open: (roomId: number) => void;
    showList: () => void;
    openList: () => void;
    send: (content: string) => void;
};

export const PreviewChatContext = createContext<PreviewChat | null>(null);

export function usePreviewChat(setOpen: (open: boolean) => void): PreviewChat {
    // 화면을 이동해도 모집과 채팅방이 같은 시점의 확정 상태를 유지한다.
    const [recruitment] = useState(() => {
        const params = new URLSearchParams(window.location.search);
        return createRecruitmentPreview(
            params.get("preview") === "recruitments" ? params.get("example") : null,
        );
    });
    const { t } = useTranslation();
    const [rooms, setRooms] = useState<PreviewChatRoom[]>(() =>
        roomPreviews.map((trip, index) => ({
            roomId: -(index + 1),
            trip,
            unread: trip.unread,
            messages: [],
        })),
    );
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
    function appendMessage(roomId: number, content: string) {
        const createdAt = new Date().toISOString();
        setRooms((previous) => {
            const room = previous.find((item) => item.roomId === roomId);
            if (!room) return previous;
            const message: ChatMessage = {
                roomId,
                messageId: (room.messages.at(-1)?.messageId ?? 0) + 1,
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
    }

    return {
        recruitment,
        addApplicationMessage(application) {
            const { viewerIsHost } = recruitment.chat(application.roomId);
            const content =
                application.status === "PENDING"
                    ? t("recruit.applicationMessage")
                    : applicationOutcome(application, viewerIsHost, t)?.notice;
            if (content) appendMessage(application.roomId, content);
        },
        openRecruitment(roomId) {
            const state = recruitment.chat(roomId);
            const peer = state.viewerIsHost ? state.guest : state.recruitment.host;
            const messages: ChatMessage[] = [];
            const { application, viewerIsHost } = state;
            if (application?.messageId) {
                const senderId = viewerIsHost ? 2 : 1;
                const createdAt = new Date().toISOString();
                messages.push({
                    roomId,
                    messageId: application.messageId,
                    senderId,
                    clientMessageId: null,
                    createdAt,
                    content: t("recruit.applicationMessage"),
                });
                const content = applicationOutcome(application, viewerIsHost, t)?.notice;
                if (content && application.outcomeMessageId) {
                    messages.push({
                        roomId,
                        messageId: application.outcomeMessageId,
                        senderId:
                            application.status === "WITHDRAWN" ? senderId : viewerIsHost ? 1 : 2,
                        clientMessageId: null,
                        createdAt,
                        content,
                    });
                }
            }
            setRooms((previous) =>
                previous.some((room) => room.roomId === roomId)
                    ? previous
                    : [
                          {
                              roomId,
                              peer,
                              unread: 0,
                              messages,
                          },
                          ...previous,
                      ],
            );
            open(roomId);
        },
        leaveRecruitmentChat(roomId) {
            setRooms((previous) => previous.filter((room) => room.roomId !== roomId));
            select(undefined);
        },
        rooms,
        current,
        open,
        showList: () => select(undefined),
        openList() {
            select(undefined);
            setOpen(true);
        },
        send(content) {
            if (current) appendMessage(current.roomId, content);
        },
    };
}
