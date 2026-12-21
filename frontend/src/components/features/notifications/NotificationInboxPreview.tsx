import { useLocation } from "react-router";
import { matchingNotificationNavigation } from "@/routing/paths";
import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { mockupRequestUrl, mockupUrl } from "@/routing/mockups";
import { cancelledCompanionRoom } from "@/data/previewCompanion";
import { previewRequestIds } from "@/data/preview";
import { NotificationInbox, type InboxItem } from "./NotificationInbox";

type PreviewItem = {
    id: string;
    sample: "match" | "welcome" | "request" | "accepted" | "cancelled";
    to?: string;
    context?: string;
    icon: InboxItem["icon"];
    section: InboxItem["section"];
    time: "justNow" | "fiveMinutes" | "halfHour" | "oneHour" | "yesterday";
};

const cancelledTarget = {
    to: mockupRequestUrl(cancelledCompanionRoom.mate.requestId, cancelledCompanionRoom.searchId),
    context: cancelledCompanionRoom.mate.nickname,
};
const cancellation: PreviewItem = {
    id: "cancelled",
    sample: "cancelled",
    icon: "matching",
    section: "today",
    time: "justNow",
    ...cancelledTarget,
};
const samples: readonly PreviewItem[] = [
    {
        id: "request",
        sample: "request",
        icon: "mail",
        section: "today",
        time: "fiveMinutes",
        to: mockupRequestUrl(previewRequestIds.received),
    },
    {
        id: "accepted",
        sample: "accepted",
        icon: "check",
        section: "today",
        time: "halfHour",
        to: mockupRequestUrl(previewRequestIds.accepted),
    },
    {
        id: "match",
        sample: "match",
        icon: "matching",
        section: "today",
        time: "oneHour",
        to: mockupUrl("matching-found"),
    },
    {
        id: "previous-acceptance",
        sample: "accepted",
        icon: "check",
        section: "earlier",
        time: "yesterday",
        ...cancelledTarget,
    },
    { id: "welcome", sample: "welcome", icon: "compass", section: "earlier", time: "yesterday" },
];

export function NotificationInboxPreview({
    simulateArrival = false,
    inline = false,
}: {
    simulateArrival?: boolean;
    inline?: boolean;
}) {
    const location = useLocation();
    const { t } = useTranslation();
    const [readIds, setReadIds] = useState(
        () => new Set<string>(["welcome", "previous-acceptance"]),
    );
    const [deletedIds, setDeletedIds] = useState(() => new Set<string>());
    const [arrived, setArrived] = useState(!simulateArrival);
    useEffect(() => {
        if (!simulateArrival) return;
        const timer = window.setTimeout(() => setArrived(true), 4000);
        return () => window.clearTimeout(timer);
    }, [simulateArrival]);
    const records = arrived ? [cancellation, ...samples] : samples;
    const items: InboxItem[] = records
        .filter((item) => !deletedIds.has(item.id))
        .map((item) => ({
            id: item.id,
            icon: item.icon,
            section: item.section,
            title: t(`inbox.messages.${item.sample}.title`),
            content: t(`inbox.messages.${item.sample}.content`),
            ...(item.context && { context: item.context }),
            ...(item.sample === "match" && { context: t("inbox.samples.match.context") }),
            time: t(`inbox.time.${item.time}`),
            isRead: readIds.has(item.id),
            ...(item.to && {
                action: { ...matchingNotificationNavigation(location), to: item.to },
            }),
        }));

    return (
        <NotificationInbox
            items={items}
            inline={inline}
            onReadChange={(id, isRead) => {
                setReadIds((current) => {
                    const next = new Set(current);
                    if (isRead) next.add(id);
                    else next.delete(id);
                    return next;
                });
            }}
            onReadAll={() => setReadIds(new Set(records.map((item) => item.id)))}
            onDelete={(id) => setDeletedIds((current) => new Set([...current, id]))}
        />
    );
}
