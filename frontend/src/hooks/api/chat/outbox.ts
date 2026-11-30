/** 아직 서버 확인을 받지 못한 내 메시지 */
export type OutgoingMessage = {
    clientMessageId: string;
    content: string;
    status: "sending" | "failed";
};

/** 서버 확인 전인 내 메시지와 그 시간 제한을 관리한다. 화면 상태는 publish로 내보낸다. */
export function createOutbox(publish: (messages: OutgoingMessage[]) => void, timeoutMs: number) {
    let messages: OutgoingMessage[] = [];
    const timers = new Map<string, ReturnType<typeof setTimeout>>();
    // 같은 clientMessageId로 다시 보낼 수 있어, 늦게 끝난 이전 시도가 진행 중인 시도를 실패로 바꾸지 않게 한다.
    const attempts = new Map<string, number>();
    let lastAttempt = 0;

    function update(next: OutgoingMessage[]) {
        messages = next;
        publish(messages);
    }

    function clearTimer(clientMessageId: string) {
        clearTimeout(timers.get(clientMessageId));
        timers.delete(clientMessageId);
    }

    function fail(clientMessageId: string) {
        clearTimer(clientMessageId);
        attempts.delete(clientMessageId);
        update(
            messages.map((message) =>
                message.clientMessageId === clientMessageId && message.status === "sending"
                    ? { ...message, status: "failed" }
                    : message,
            ),
        );
    }

    function failAttempt(clientMessageId: string, attempt: number) {
        if (attempts.get(clientMessageId) === attempt) fail(clientMessageId);
    }

    return {
        add(clientMessageId: string, content: string) {
            update([...messages, { clientMessageId, content, status: "sending" }]);
        },
        /** 보낸 뒤 확인을 기다린다. 시간 안에 확인이 없으면 실패로 바꾼다. 실패를 알릴 때 쓸 시도 번호를 돌려준다. */
        wait(clientMessageId: string): number {
            clearTimer(clientMessageId);
            const attempt = ++lastAttempt;
            attempts.set(clientMessageId, attempt);
            timers.set(
                clientMessageId,
                setTimeout(() => failAttempt(clientMessageId, attempt), timeoutMs),
            );
            return attempt;
        },
        fail,
        /** 이 시도가 가장 최근 시도일 때만 실패로 바꾼다. */
        failAttempt,
        failAll() {
            timers.forEach((timer) => clearTimeout(timer));
            timers.clear();
            attempts.clear();
            if (messages.some((message) => message.status === "sending"))
                update(
                    messages.map((message) =>
                        message.status === "sending" ? { ...message, status: "failed" } : message,
                    ),
                );
        },
        /** 다시 보낼 내용. 실패한 메시지가 아니면 null */
        resend(clientMessageId: string): string | null {
            const message = messages.find((item) => item.clientMessageId === clientMessageId);
            if (!message || message.status !== "failed") return null;
            update(
                messages.map((item) => (item === message ? { ...item, status: "sending" } : item)),
            );
            return message.content;
        },
        remove(clientMessageIds: ReadonlySet<string>) {
            clientMessageIds.forEach((clientMessageId) => {
                clearTimer(clientMessageId);
                attempts.delete(clientMessageId);
            });
            if (messages.some((message) => clientMessageIds.has(message.clientMessageId)))
                update(
                    messages.filter((message) => !clientMessageIds.has(message.clientMessageId)),
                );
        },
    };
}

export type Outbox = ReturnType<typeof createOutbox>;
