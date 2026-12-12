import type { RoomSummary } from "@/hooks/chatContext";
import { pollWhileVisible } from "../matching/pollWhileVisible";
import { useEffect, useState } from "react";
import { api } from "@/api/api";

// 목록을 다시 여는 GET이 직전 방의 읽음 저장보다 먼저 끝날 수 있다.
const changed = new EventTarget();
export function notifyRoomRead() {
    changed.dispatchEvent(new Event("read"));
}

export function useRoomList(enabled: boolean) {
    const [rooms, setRooms] = useState<RoomSummary[]>();
    const [failed, setFailed] = useState(false);
    const [revision, refresh] = useState(0);
    useEffect(() => {
        if (!enabled) return;
        const update = () => refresh((n) => n + 1);
        changed.addEventListener("read", update);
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
            changed.removeEventListener("read", update);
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
