import { useState, useSyncExternalStore } from "react";
import { useTranslation } from "react-i18next";
import { createRecruitmentPreview } from "@/data/previewRecruitment";
import { notificationMessageKeys } from "@/i18n/notification";
import { mockupUrl } from "@/routing/mockups";
import { NotificationInbox, type InboxItem } from "./NotificationInbox";

type PreviewProps = {
    source?: ReturnType<typeof createRecruitmentPreview>["inbox"] | undefined;
    inline?: boolean;
};

export function NotificationInboxPreview({ source, inline = false }: PreviewProps) {
    const { t } = useTranslation();
    const [inbox] = useState(() => source ?? createRecruitmentPreview().inbox);
    const notices = useSyncExternalStore(inbox.subscribe, inbox.getSnapshot);
    const { userId } = inbox.viewer;
    const items: InboxItem[] = notices
        .filter((item) => item.recipient.userId === userId)
        .map(({ id, type, target, context, time, isRead }) => {
            const key = notificationMessageKeys[type];
            return {
                id,
                title: t(`inbox.messages.${key}.title`),
                content: t(`inbox.messages.${key}.content`),
                time: t(`inbox.time.${time}`),
                section: time === "yesterday" ? "earlier" : "today",
                icon: type === "WELCOME" ? "compass" : "matching",
                isRead,
                ...(context && { context }),
                ...(target && {
                    action: { to: `${mockupUrl("recruitments")}&${target.key}=${target.id}` },
                }),
            };
        });
    return (
        <NotificationInbox
            items={items}
            inline={inline}
            onReadChange={inbox.mark}
            onReadAll={() => inbox.readAll(userId)}
            onDelete={inbox.delete}
        />
    );
}
