import { useEffect } from "react";
import { listenChatEvents } from "@/api/chat/chatSocket";
import { startRealtime, stopRealtime } from "@/api/realtime/realtimeSocket";

/**
 * 로그인한 회원이 있는 동안 탭의 실시간 연결 하나를 유지하고, 연결 직후 개인 이벤트 큐를 구독한다.
 * 화면은 구독을 바꾸지 않고 받을 방만 등록한다. 회원이 바뀌면 이전 회원의 구독이 남지 않도록 연결을 새로 연다.
 */
export function useRealtimeConnection(userId: number | null): void {
    useEffect(() => {
        if (userId === null) return;
        listenChatEvents();
        startRealtime();
        return stopRealtime;
    }, [userId]);
}
