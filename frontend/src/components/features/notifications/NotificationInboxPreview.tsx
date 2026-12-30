import { useLocation } from "react-router";
import { matchingNotificationNavigation } from "@/routing/paths";
import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { mockupRequestUrl, mockupUrl } from "@/routing/mockups";
import { previewCompanionRoom } from "@/data/previewCompanion";
import { previewMatching } from "@/data/preview";
import { NotificationInbox, type InboxItem } from "./NotificationInbox";

type PreviewItem = {
    id: string;
    sample: "match" | "welcome" | "request" | "accepted" | "rejected";
    to?: string;
    context?: string;
    icon: InboxItem["icon"];
    section: InboxItem["section"];
    time: "justNow" | "fiveMinutes" | "halfHour" | "oneHour" | "yesterday";
};

const newMatch: PreviewItem = {
    id: "match",
    sample: "match",
    icon: "matching",
    section: "today",
    time: "justNow",
    to: `${mockupUrl("matching-found")}&searchId=${previewMatching.searchId}`,
};
const samples: readonly PreviewItem[] = [
    {
        id: "request",
        sample: "request",
        icon: "mail",
        section: "today",
        time: "fiveMinutes",
        context: previewMatching.received.nickname,
        to: mockupRequestUrl(previewMatching.received.requestId, previewMatching.searchId),
    },
    {
        id: "rejected",
        sample: "rejected",
        icon: "request-declined",
        section: "today",
        time: "halfHour",
        context: previewMatching.rejected.nickname,
        to: mockupRequestUrl(previewMatching.rejected.requestId, previewMatching.searchId),
    },
    {
        id: "accepted",
        sample: "accepted",
        icon: "check",
        section: "today",
        time: "oneHour",
        context: previewCompanionRoom.mate.nickname,
        to: mockupRequestUrl(previewCompanionRoom.mate.requestId, previewCompanionRoom.searchId),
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
    const [readIds, setReadIds] = useState(() => new Set<string>(["welcome"]));
    const [deletedIds, setDeletedIds] = useState(() => new Set<string>());
    const [arrived, setArrived] = useState(!simulateArrival);
    useEffect(() => {
        if (!simulateArrival) return;
        const timer = window.setTimeout(() => setArrived(true), 4000);
        return () => window.clearTimeout(timer);
    }, [simulateArrival]);
    const records = arrived ? [newMatch, ...samples] : samples;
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
