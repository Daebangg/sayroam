import type { TFunction } from "i18next";
import type { components } from "@/api/generated/schema";

type NotificationMessage = Pick<components["schemas"]["NotificationResponse"], "type" | "content">;

export const notificationMessageKeys = {
    WELCOME: "welcome",
    RECRUITMENT_CHAT_OPENED: "chatOpened",
    RECRUITMENT_APPLIED: "application",
    RECRUITMENT_ACCEPTED: "joined",
    RECRUITMENT_REJECTED: "declined",
    RECRUITMENT_PLAN_CHANGED: "planChanged",
    RECRUITMENT_MEMBER_LEFT: "memberLeft",
    RECRUITMENT_MEMBER_REMOVED: "removed",
    RECRUITMENT_TRIP_CONFIRMED: "tripConfirmed",
    COMPANION_MATCH_FOUND: "match",
    COMPANION_REQUEST: "request",
    COMPANION_ACCEPTED: "accepted",
    COMPANION_REJECTED: "rejected",
    COMPANION_CANCELLED: "cancelled",
} as const satisfies Record<NotificationMessage["type"], string>;

export function localizeNotificationContent(
    notification: NotificationMessage,
    t: TFunction,
): string {
    return t(`inbox.messages.${notificationMessageKeys[notification.type]}.content`);
}
