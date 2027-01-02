import { useState, useSyncExternalStore } from "react";
import { useTranslation } from "react-i18next";
import { DropdownMenu } from "@/components/ui";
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
    const { viewer } = inbox;
    const [selected, select] = useState(viewer.userId);
    const recipients = new Map([[viewer.userId, t("mockup.myInbox")]]);
    if (inline && source) {
        for (const { recipient } of notices) {
            if (recipient.userId !== viewer.userId)
                recipients.set(
                    recipient.userId,
                    t("mockup.recipientInbox", { name: recipient.nickname }),
                );
        }
    }
    const userId = recipients.has(selected) ? selected : viewer.userId;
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
                // 다른 수신자 미리보기에서는 내 계정으로 상대의 채팅을 열지 않는다.
                ...(userId === viewer.userId &&
                    target && {
                        action: { to: `${mockupUrl("recruitments")}&${target.key}=${target.id}` },
                    }),
            };
        });
    return (
        <>
            {recipients.size > 1 && (
                <div className="roam-preview__recipient">
                    <DropdownMenu
                        label={t("mockup.inboxRecipient")}
                        value={String(userId)}
                        options={Array.from(recipients, ([id, label]) => ({
                            value: String(id),
                            label,
                        }))}
                        onChange={(value) => select(Number(value))}
                    />
                </div>
            )}
            <NotificationInbox
                key={userId}
                items={items}
                inline={inline}
                onReadChange={inbox.mark}
                onReadAll={() => inbox.readAll(userId)}
                onDelete={inbox.delete}
            />
        </>
    );
}
