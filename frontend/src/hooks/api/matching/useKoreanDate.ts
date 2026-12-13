import { useEffect, useState } from "react";

const day = 24 * 60 * 60 * 1000;
const koreaOffset = 9 * 60 * 60 * 1000;

export function koreanDate() {
    return new Date(Date.now() + koreaOffset).toISOString().slice(0, 10);
}

// 자정에 한 번 갱신하고, 절전이나 백그라운드에서 놓친 날짜 변경은 복귀할 때 반영한다.
export function useKoreanDate() {
    const [today, setToday] = useState(koreanDate);
    useEffect(() => {
        let timer: number;
        function update() {
            window.clearTimeout(timer);
            if (document.hidden) return;
            setToday(koreanDate());
            timer = window.setTimeout(update, day - ((Date.now() + koreaOffset) % day));
        }
        update();
        document.addEventListener("visibilitychange", update);
        window.addEventListener("focus", update);
        window.addEventListener("pageshow", update);
        return () => {
            window.clearTimeout(timer);
            document.removeEventListener("visibilitychange", update);
            window.removeEventListener("focus", update);
            window.removeEventListener("pageshow", update);
        };
    }, []);
    return today;
}
