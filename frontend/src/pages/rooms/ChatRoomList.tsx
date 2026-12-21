import { useRoomList } from "@/hooks/api/chat/useRoomList";
import { useContext, useState } from "react";
import { useTranslation } from "react-i18next";
import {
    Avatar,
    Spinner,
    Badge,
    Button,
    Icon,
    TextField,
    TravelArtwork,
    NotificationBadge,
} from "@/components/ui";
import { PreviewChatContext, type PreviewChatRoom } from "@/hooks/usePreviewChat";
import { LiveChatContext, type RoomSummary } from "@/hooks/chatContext";
import { formatTime } from "@/i18n/locale";

const filters = ["all", "unread", "trip", "companion"] as const;
const filterIcons = {
    all: "conversation",
    unread: "mail",
    trip: "trips",
    companion: "matching",
} as const;
type ChatFilter = (typeof filters)[number];

type ListRoom = RoomSummary & {
    scene?: NonNullable<PreviewChatRoom["trip"]>["scene"];
    time?: string;
};

export function ChatRoomList({
    hidden = false,
    active = true,
    panel = false,
}: {
    hidden?: boolean;
    active?: boolean;
    panel?: boolean;
}) {
    const { t } = useTranslation();
    const chat = useContext(PreviewChatContext);
    const live = useContext(LiveChatContext);
    const { rooms, failed, retry } = useRoomList(!!live && active && !hidden);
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
    function title(room: RoomSummary) {
        return room.roomType === "TRIP"
            ? room.tripTitle || t("trips.untitled")
            : room.companionNickname || t("navigation.matching");
    }
    const [query, setQuery] = useState("");
    const [filter, setFilter] = useState<ChatFilter>("all");

    const keyword = query.trim().toLocaleLowerCase();
    const matches = (items ?? []).filter((room) =>
        title(room).toLocaleLowerCase().includes(keyword),
    );
    const groups = {
        all: matches,
        unread: matches.filter((room) => room.unreadCount > 0),
        trip: matches.filter((room) => room.roomType === "TRIP"),
        companion: matches.filter((room) => room.roomType === "COMPANION"),
    };
    const visible = groups[filter];
    const rows = (
        <RoomRows
            rooms={visible}
            title={title}
            open={(room) => (chat ? chat.open(room.roomId) : live?.open(room))}
        />
    );
    const feedback = failed ? (
        <div className="trip-chat__state" role="alert">
            <p>{t("rooms.loadError")}</p>
            <Button variant="outline" onClick={retry}>
                {t("tripDetail.retry")}
            </Button>
        </div>
    ) : !items ? (
        <div className="trip-chat__state">
            <Spinner label={t("rooms.loading")} />
        </div>
    ) : null;
    const emptyLabel = keyword
        ? "mockup.chat.empty"
        : filter === "unread"
          ? "mockup.chat.caughtUp"
          : filter === "trip"
            ? "rooms.noTrips"
            : filter === "companion"
              ? "rooms.noCompanions"
              : "rooms.empty";
    const content =
        feedback ??
        (visible.length ? (
            rows
        ) : (
            <div role="status" className="chat-list-empty">
                <span className="chat-list-empty__icon">
                    <Icon
                        name={
                            keyword ? "search" : filter === "unread" ? "check" : filterIcons[filter]
                        }
                    />
                </span>
                <strong>{t(emptyLabel)}</strong>
                {keyword ? (
                    <Button variant="plain" onClick={() => setQuery("")}>
                        {t("rooms.clearSearch")}
                    </Button>
                ) : (
                    filter === "all" && <p>{t("rooms.emptyHint")}</p>
                )}
            </div>
        ));
    if (!panel) return content;
    return (
        <div className="preview-chat-list" hidden={hidden}>
            <div className="preview-chat-search">
                <Icon name="search" variant="outline" />
                <TextField
                    type="search"
                    label={t("mockup.chat.search")}
                    placeholder={t("mockup.chat.search")}
                    autoComplete="off"
                    value={query}
                    onChange={(event) => setQuery(event.currentTarget.value)}
                />
            </div>
            <div
                className="ui-filter-chips roam-status-filters preview-chat-tabs"
                role="group"
                aria-label={t("mockup.chat.filter")}
            >
                {filters.map((value) => (
                    <Button
                        key={value}
                        className="ui-filter-chip roam-status-chip"
                        variant="plain"
                        aria-pressed={filter === value}
                        onClick={() => setFilter(value)}
                    >
                        <Icon name={filterIcons[value]} />
                        {t("roamMatePreview.found.filterCount", {
                            label: t(`mockup.chat.${value}`),
                            count: groups[value].length,
                        })}
                    </Button>
                ))}
            </div>
            <div className="preview-chat-scroll" key={filter + ":" + keyword}>
                {content}
            </div>
        </div>
    );
}

function RoomRows({
    rooms,
    title,
    open,
}: {
    rooms: ListRoom[];
    title: (room: RoomSummary) => string;
    open: (room: RoomSummary) => void;
}) {
    const { t, i18n } = useTranslation();
    return rooms.map((room) => {
        const trip = room.roomType === "TRIP";
        const cancelled = !trip && room.roomStatus === "CLOSED";
        return (
            <Button
                key={room.roomId}
                variant="plain"
                className="room-preview-row preview-chat-row"
                data-cancelled={cancelled || undefined}
                data-unread={room.unreadCount > 0 || undefined}
                onClick={() => open(room)}
            >
                {trip ? (
                    <TravelArtwork scene={room.scene ?? "island"} />
                ) : (
                    <Avatar src={room.companionProfileImageUrl} />
                )}
                <span className="room-preview-row__body">
                    <span className="preview-chat-name">
                        <strong>{title(room)}</strong>
                        <Badge
                            tone={cancelled ? "neutral" : trip ? "success" : "brand"}
                            label={t(trip ? "navigation.trips" : "navigation.matching")}
                        />
                        {cancelled && <Badge tone="warm" label={t("mockup.cancelledMatch")} />}
                    </span>
                    <span>
                        {room.lastMessage ??
                            t(cancelled ? "mockup.noMessages" : "mockup.firstMessage")}
                    </span>
                </span>
                <span className="room-preview-row__aside">
                    {room.lastMessageAt ? (
                        <time dateTime={room.lastMessageAt}>
                            {formatTime(
                                i18n.resolvedLanguage ?? "ko",
                                new Date(room.lastMessageAt),
                            )}
                        </time>
                    ) : trip ? (
                        room.time
                    ) : null}
                    <NotificationBadge
                        count={room.unreadCount}
                        label={t("mockup.unread", { count: room.unreadCount })}
                    />
                </span>
            </Button>
        );
    });
}
