import { useContext } from "react";
import { useTranslation } from "react-i18next";
import { useRoomList } from "./api/chat/useRoomList";
import { LiveChatContext, type RoomSummary } from "./chatContext";
import { PreviewChatContext, type PreviewChatRoom } from "./usePreviewChat";

export type ListRoom = RoomSummary & {
    scene?: NonNullable<PreviewChatRoom["trip"]>["scene"];
    time?: string;
};

export function useChatRoomList(active = true) {
    const { t } = useTranslation();
    const chat = useContext(PreviewChatContext);
    const live = useContext(LiveChatContext);
    const { rooms, failed, retry } = useRoomList(!!live && !chat && active);
    const items: ListRoom[] | undefined = chat
        ? chat.rooms.map((room) => {
              const last = room.messages.at(-1);
              return {
                  roomId: room.roomId,
                  unreadCount: room.unread,
                  lastMessage: last?.content ?? (room.trip ? t(room.trip.message) : null),
                  lastMessageAt: last?.createdAt ?? null,
                  roomStatus: room.closed ? "CLOSED" : "ACTIVE",
                  roomType: room.trip ? "TRIP" : "COMPANION",
                  tripTitle: room.trip ? t(room.trip.title) : null,
                  companionNickname: room.mate?.nickname ?? null,
                  companionProfileImageUrl: room.mate?.profileImageUrl ?? null,
                  ...(room.trip && { scene: room.trip.scene, time: t(room.trip.time) }),
              };
          })
        : rooms;
    return {
        items,
        failed,
        retry,
        open: (room: RoomSummary) => (chat ? chat.open(room.roomId) : live?.open(room)),
    };
}
