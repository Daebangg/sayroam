import { ChatRoomList } from "./ChatRoomList";
import { LiveChatContext } from "@/hooks/chatContext";
import { useContext } from "react";
import { useTranslation } from "react-i18next";

export function RoomsPage() {
    const live = useContext(LiveChatContext);
    const { t } = useTranslation();
    return (
        <main
            id="main-content"
            tabIndex={-1}
            className="workspace-page workspace-page--list travel-workspace"
        >
            <div className="page-heading">
                <div>
                    <p className="page-eyebrow">{t("mockup.stayConnected")}</p>
                    <h1>{t("rooms.heading")}</h1>
                </div>
            </div>
            <div className="travel-list-panel">
                <ChatRoomList key={live?.userId} />
            </div>
        </main>
    );
}
