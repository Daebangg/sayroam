import { useTranslation } from "react-i18next";
import {
    NotificationInbox,
    type InboxItem,
} from "@/components/features/notifications/NotificationInbox";
import { useNotifications } from "@/hooks/api/notifications/useNotifications";
import { localizeNotificationContent, notificationMessageKeys } from "@/i18n/notification";
import { formatDate } from "@/i18n/locale";
import { useLocation } from "react-router";
import { isRecruitmentDetail, recruitmentUrl, tripDetailPath } from "@/routing/paths";

export function NotificationCenter({ enabled }: { enabled: boolean }) {
    const inbox = useNotifications(enabled);
    const location = useLocation();
    const { t, i18n } = useTranslation();
    const now = new Date();
    const items: InboxItem[] = inbox.notifications.map((item) => {
        const date = new Date(item.createdAt);
        return {
            id: String(item.id),
            title: t(`inbox.messages.${notificationMessageKeys[item.type]}.title`),
            content: localizeNotificationContent(item, t),
            ...(item.context && { context: item.context }),
            time: formatDate(i18n.resolvedLanguage ?? "ko", item.createdAt),
            section: date.toDateString() === now.toDateString() ? "today" : "earlier",
            icon: item.type === "WELCOME" ? "compass" : "matching",
            ...(item.targetId !== null &&
                item.targetType === "RECRUITMENT_CHAT" && {
                    action: { to: recruitmentUrl("chat", item.targetId) },
                }),
            ...(item.targetId !== null &&
                item.targetType === "RECRUITMENT_APPLICATION" && {
                    action: { to: recruitmentUrl("application", item.targetId) },
                }),
            ...(item.targetId !== null &&
                item.targetType === "RECRUITMENT" && {
                    action: {
                        to: isRecruitmentDetail(location, item.targetId)
                            ? location.pathname + location.search
                            : recruitmentUrl("post", item.targetId),
                    },
                }),
            ...(item.targetId !== null &&
                item.targetType === "TRIP" && { action: { to: tripDetailPath(item.targetId) } }),
            isRead: item.isRead,
        };
    });
    return (
        <NotificationInbox
            items={items}
            summary={inbox.summary}
            arrivalVersion={inbox.arrivalVersion}
            loading={inbox.loading}
            loaded={inbox.listLoaded}
            busy={inbox.changing}
            error={inbox.error}
            hasMore={inbox.hasMore}
            loadingMore={inbox.loadingMore}
            onOpenChange={inbox.setOpen}
            onFilterChange={inbox.setUnreadOnly}
            onRetry={inbox.reload}
            onLoadMore={() => void inbox.loadMore()}
            onReadChange={(id, isRead) => void inbox.setRead(Number(id), isRead)}
            onReadAll={() => void inbox.readAll()}
            onDelete={(id) => void inbox.delete(Number(id))}
        />
    );
}
