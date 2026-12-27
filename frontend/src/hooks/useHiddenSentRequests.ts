import { useState } from "react";

function readHiddenSentRequests(scope: string): Set<string> {
    const key = `sayroam:hidden-sent-requests:${scope}`;
    try {
        const ids: unknown = JSON.parse(localStorage.getItem(key) ?? "[]");
        return new Set(
            Array.isArray(ids) ? ids.filter((id): id is string => typeof id === "string") : [],
        );
    } catch {
        return new Set();
    }
}

// 모집별로 숨긴 신청 번호만 저장한다. 원본 신청과 채팅 이력은 유지한다.
export function useHiddenSentRequests(scope: string) {
    const key = `sayroam:hidden-sent-requests:${scope}`;
    const [hidden, setHidden] = useState(() => readHiddenSentRequests(scope));

    function hide(id: string) {
        const next = new Set([...readHiddenSentRequests(scope), ...hidden, id]);
        setHidden(next);
        try {
            localStorage.setItem(key, JSON.stringify([...next]));
        } catch {
            // 브라우저가 저장을 차단한 경우 현재 화면에서만 숨긴다.
        }
    }
    return { hidden, hide };
}
