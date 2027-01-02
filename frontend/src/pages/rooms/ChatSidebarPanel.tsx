import { RecruitmentChatPanel } from "../recruitment/RecruitmentChatPanel";
import { useContext, useEffect, useLayoutEffect, useRef, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { Avatar, Button, Icon, ModalCloseButton, Tooltip } from "@/components/ui";
import { PreviewChatContext } from "@/hooks/usePreviewChat";
import { ChatRoomList } from "./ChatRoomList";
import { LiveChatContext, type ChatTarget } from "@/hooks/chatContext";
import { useRoomList } from "@/hooks/api/chat/useRoomList";
import { useTripChat } from "@/hooks/api/chat/useTripChat";
import { useChatUnread } from "@/hooks/api/chat/useChatUnread";
import type { ChatSidebarProps } from "@/components/features/chat/ChatSidebar";
export function ChatSidebarPanel({ id, open, setOpen, toggle, trigger }: ChatSidebarProps) {
    const { t } = useTranslation();
    const chat = useContext(PreviewChatContext);
    const room = chat?.current;
    const live = useContext(LiveChatContext);
    const selected = live?.current ?? room;
    const back = (
        <Tooltip content={t("mockup.chat.back")} touchHint>
            <Button
                variant="ghost"
                className="icon-button preview-chat-back"
                aria-label={t("mockup.chat.back")}
                onClick={live?.showList ?? chat?.showList}
            >
                <Icon name="arrow" variant="outline" />
            </Button>
        </Tooltip>
    );
    const panel = useRef<HTMLElement>(null);
    useLayoutEffect(() => {
        if (open) panel.current?.focus({ preventScroll: true });
    }, [open]);

    useEffect(() => {
        function shortcut(event: KeyboardEvent) {
            if (
                event.defaultPrevented ||
                event.repeat ||
                event.isComposing ||
                event.code !== "KeyC" ||
                !event.altKey ||
                event.ctrlKey ||
                event.metaKey ||
                event.shiftKey
            )
                return;
            if (
                document.querySelector("dialog:modal, [aria-modal='true']") ||
                (event.target instanceof HTMLElement &&
                    (event.target.isContentEditable ||
                        event.target.closest("input, textarea, select")))
            )
                return;
            event.preventDefault();
            trigger.current?.focus({ preventScroll: true });
            toggle();
        }
        window.addEventListener("keydown", shortcut);
        return () => window.removeEventListener("keydown", shortcut);
    }, [toggle, trigger]);

    function close() {
        setOpen(false);
        trigger.current?.focus({ preventScroll: true });
    }

    return (
        <aside
            ref={panel}
            id={id}
            className="edge-panel chat-sidebar"
            hidden={!open}
            inert={!open}
            tabIndex={-1}
            aria-labelledby={selected ? "trip-chat-title" : `${id}-title`}
            onKeyDown={(event) => {
                if (event.key === "Escape" && !event.nativeEvent.isComposing) {
                    event.preventDefault();
                    event.stopPropagation();
                    close();
                }
            }}
        >
            {live?.current ? (
                <LiveRoom
                    key={live.current.roomId}
                    target={live.current}
                    myUserId={live.userId}
                    open={open}
                    back={back}
                    close={close}
                />
            ) : chat && room ? (
                <RecruitmentChatPanel
                    key={room.roomId}
                    title={room.trip ? t(room.trip.title) : room.peer.nickname}
                    recruitmentRoomId={room.peer && open ? room.roomId : null}
                    myUserId={1}
                    status="ready"
                    connection="connected"
                    members={[
                        { userId: 1, nickname: "", profileImageUrl: null, status: "JOINED" },
                        {
                            userId: 2,
                            nickname: room.peer?.nickname ?? "하늘",
                            profileImageUrl: room.peer?.profileImageUrl ?? null,
                            status: "JOINED",
                        },
                    ]}
                    messages={
                        room.trip
                            ? [
                                  {
                                      roomId: room.roomId,
                                      messageId: 0,
                                      senderId: 2,
                                      clientMessageId: null,
                                      content: t(room.trip.message),
                                      createdAt: "2026-12-12T01:24:00Z",
                                  },
                                  ...room.messages,
                              ]
                            : room.messages
                    }
                    outgoing={[]}
                    syncFailed={false}
                    onSend={chat.send}
                    onRetry={() => {}}
                    onDiscard={() => {}}
                    onRetrySync={() => {}}
                    onReload={() => {}}
                    onInvite={() => {}}
                    onClose={close}
                    headerStart={
                        <>
                            {back}
                            {room.peer && <Avatar src={room.peer.profileImageUrl} />}
                        </>
                    }
                />
            ) : (
                <>
                    <header className="chat-sidebar__header">
                        <h2 id={`${id}-title`}>{t("navigation.chat")}</h2>
                        <ModalCloseButton inline onClose={close} />
                    </header>
                </>
            )}
            {(chat || live) && <ChatRoomList panel active={open} hidden={!!selected} />}
        </aside>
    );
}

function LiveRoom({
    target,
    myUserId,
    open,
    back,
    close,
}: {
    target: ChatTarget;
    myUserId: number;
    open: boolean;
    back: ReactNode;
    close: () => void;
}) {
    const { t } = useTranslation();
    const chat = useTripChat(target.roomId, myUserId);
    useChatUnread({
        roomId: target.roomId,
        myUserId,
        status: chat.status,
        messages: chat.messages,
        syncedUntil: chat.syncedUntil,
        reading: open && chat.status === "ready",
    });
    const companion = target.roomType === "COMPANION";
    const { rooms } = useRoomList(
        open && companion && target.roomStatus !== "CLOSED" && !chat.roomClosed,
    );
    const closed =
        target.roomStatus === "CLOSED" ||
        chat.roomClosed ||
        rooms?.some((room) => room.roomId === target.roomId && room.roomStatus === "CLOSED");
    const mate = companion
        ? chat.members.find((member) => member.userId !== myUserId && member.status === "JOINED")
        : undefined;
    return (
        <RecruitmentChatPanel
            title={
                companion
                    ? (mate?.nickname ?? target.companionNickname ?? t("navigation.matching"))
                    : target.tripTitle || t("trips.untitled")
            }
            headerStart={
                <>
                    {back}
                    {companion && (
                        <Avatar
                            src={mate ? mate.profileImageUrl : target.companionProfileImageUrl}
                        />
                    )}
                </>
            }
            recruitmentRoomId={
                open && companion && !closed && chat.status === "ready" ? target.roomId : null
            }
            myUserId={myUserId}
            status={chat.status}
            connection={chat.connection}
            members={chat.members}
            messages={chat.messages}
            readOnlyNotice={closed ? t("mockup.cancelledChat") : undefined}
            outgoing={chat.outgoing}
            syncFailed={chat.syncFailed}
            onSend={chat.send}
            onRetry={chat.retry}
            onDiscard={chat.discard}
            onRetrySync={chat.retrySync}
            onReload={chat.reload}
            onClose={close}
        />
    );
}
