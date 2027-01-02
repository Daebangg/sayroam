import { useEffect, useState, type ReactNode } from "react";

// 빠른 화면 전환에서는 로딩 표시만 생략하고, 실제 데이터는 도착하는 즉시 보여 준다.
export function DelayedLoading({
    children,
    immediate = false,
}: {
    children: ReactNode;
    immediate?: boolean;
}) {
    const [visible, setVisible] = useState(false);
    useEffect(() => {
        if (immediate) return;
        const timer = window.setTimeout(() => setVisible(true), 300);
        return () => window.clearTimeout(timer);
    }, [immediate]);
    return immediate || visible ? children : null;
}
