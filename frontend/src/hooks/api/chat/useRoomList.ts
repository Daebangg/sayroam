import type { RoomSummary } from "@/hooks/chatContext";
import { pollWhileVisible } from "../matching/pollWhileVisible";
import { useEffect, useState } from "react";
import { api } from "@/api/api";

// 읽음 저장과 동행 취소가 완료되면 열린 목록과 대화방의 상태를 다시 조회한다.
const changed = new EventTarget();
export function notifyRoomChange() {
    changed.dispatchEvent(new Event("change"));
}

export function useRoomList(enabled: boolean) {
    const [rooms, setRooms] = useState<RoomSummary[]>();
    const [failed, setFailed] = useState(false);
    const [revision, refresh] = useState(0);
    useEffect(() => {
        if (!enabled) return;
        const update = () => refresh((n) => n + 1);
        changed.addEventListener("change", update);
        const stop = pollWhileVisible(
            async (signal) => {
                try {
                    const result = await api.call("listMyRooms", { signal });
                    if (!signal.aborted) {
                        setRooms(result.rooms);
                        setFailed(false);
                    }
                } catch {
                    if (!signal.aborted) setFailed(true);
                }
                return 15000;
            },
            () => setFailed(true),
        );
        return () => {
            stop();
            changed.removeEventListener("change", update);
        };
    }, [enabled, revision]);
    return {
        rooms,
        failed,
        retry() {
            setFailed(false);
            refresh((n) => n + 1);
        },
    };
}
