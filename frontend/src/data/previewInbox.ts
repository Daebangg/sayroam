import type { Notification } from "@/hooks/notification.types";
import type { Profile } from "@/hooks/recruitment.types";

type Notice = {
    id: string;
    recipient: Profile;
    isRead: boolean;
    time: "justNow" | "fiveMinutes" | "halfHour" | "oneHour" | "yesterday";
    type: Extract<
        Notification["type"],
        | "WELCOME"
        | "RECRUITMENT_CHAT_OPENED"
        | "RECRUITMENT_APPLIED"
        | "RECRUITMENT_ACCEPTED"
        | "RECRUITMENT_REJECTED"
    >;
    postId?: number;
    context?: string;
    target?: { key: "chat" | "application"; id: number };
};

export function createPreviewInbox(viewer: Profile) {
    const listeners = new Set<() => void>();
    let notices: Notice[] = [
        { id: "welcome", type: "WELCOME", recipient: viewer, time: "yesterday", isRead: true },
    ];
    function update(next: Notice[]) {
        notices = next;
        listeners.forEach((listener) => listener());
    }
    return {
        viewer,
        subscribe(listener: () => void) {
            listeners.add(listener);
            return () => listeners.delete(listener);
        },
        getSnapshot: () => notices,
        send(notice: Omit<Notice, "isRead" | "id"> & { target: NonNullable<Notice["target"]> }) {
            const id = notice.type + "-" + notice.target.id;
            if (!notices.some((item) => item.id === id))
                update([{ ...notice, id, isRead: false }, ...notices]);
        },
        mark(id: string, isRead: boolean) {
            update(notices.map((item) => (item.id === id ? { ...item, isRead } : item)));
        },
        readAll(userId: number) {
            update(
                notices.map((item) =>
                    item.recipient.userId === userId ? { ...item, isRead: true } : item,
                ),
            );
        },
        delete(id: string) {
            update(notices.filter((item) => item.id !== id));
        },
        removePost(id: number) {
            update(notices.filter((item) => item.postId !== id));
        },
    };
}
