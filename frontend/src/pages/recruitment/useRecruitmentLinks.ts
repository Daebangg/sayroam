import { useContext } from "react";
import { PreviewChatContext } from "@/hooks/usePreviewChat";
import { LiveChatContext, type ChatTarget } from "@/hooks/chatContext";
import { mockupUrl } from "@/routing/mockups";
import { pagePaths, recruitmentUrl, tripDetailPath } from "@/routing/paths";

export function useRecruitmentLinks() {
    const preview = useContext(PreviewChatContext);
    const live = useContext(LiveChatContext);
    return {
        preview,
        root: preview ? mockupUrl("recruitments") : pagePaths.recruitments,
        link: (type: "chat" | "post", id: number) =>
            preview ? mockupUrl("recruitments") + "&" + type + "=" + id : recruitmentUrl(type, id),
        trip: (id: number) => (preview ? mockupUrl("trips") : tripDetailPath(id)),
        open: (room: ChatTarget) => {
            if (preview) preview.openRecruitment(room.roomId);
            else live?.open(room);
        },
        leave: (id: number) => {
            if (preview) preview.leaveRecruitmentChat(id);
            else live?.showList();
        },
    };
}
