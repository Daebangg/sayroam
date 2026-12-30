import { useLayoutEffect, useRef, type ReactNode } from "react";
import { createPortal } from "react-dom";

type DragPreviewProps = {
    /** 끌기를 시작한 화면 좌표. 이후에는 포인터를 직접 따라간다. */
    x: number;
    y: number;
    children: ReactNode;
};

/** 끌고 있는 항목을 포인터 옆에 띄운다. 움직일 때마다 다시 렌더링하지 않도록 위치는 DOM에 바로 쓴다. */
export function DragPreview({ x, y, children }: DragPreviewProps) {
    const ref = useRef<HTMLDivElement>(null);
    useLayoutEffect(() => {
        const place = (left: number, top: number) => {
            if (ref.current) ref.current.style.transform = `translate(${left}px, ${top}px)`;
        };
        const follow = (event: PointerEvent) => {
            if (event.isPrimary) place(event.clientX, event.clientY);
        };
        place(x, y);
        window.addEventListener("pointermove", follow);
        return () => window.removeEventListener("pointermove", follow);
    }, [x, y]);
    return createPortal(
        <div ref={ref} className="ui-drag-preview" aria-hidden="true">
            <div className="ui-drag-preview__card">{children}</div>
        </div>,
        document.body,
    );
}
