import {
    useEffect,
    useRef,
    useState,
    type KeyboardEvent as ReactKeyboardEvent,
    type MouseEvent as ReactMouseEvent,
    type PointerEvent as ReactPointerEvent,
    type RefObject,
} from "react";
import type { TripPlace } from "@/hooks/trip.types";
import { dropOrder, isSameTarget, stepTarget, type PlaceTarget } from "./placeTarget";
import { tripPlaceId, tripSectionId, type TripSection } from "./tripDays";

type Point = { x: number; y: number };

export type PlaceDrag = {
    place: TripPlace;
    from: PlaceTarget;
    /** 지금 놓으면 들어갈 자리. 일정 밖이면 null */
    target: PlaceTarget | null;
    /** 포인터로 끌기 시작한 좌표. 키보드로 옮기는 중이면 null */
    start: Point | null;
};

type PlaceDragOptions = {
    root: RefObject<HTMLElement | null>;
    sections: TripSection[];
    disabled: boolean;
    /** 저장까지 끝나 옮겨졌으면 true */
    onMove: (place: TripPlace, target: PlaceTarget) => Promise<boolean>;
};

/** 손잡이를 이만큼 움직여야 끌기로 본다. */
const DRAG_THRESHOLD = 4;
/** 일정 영역에서 이만큼까지 벗어나도 놓을 수 있다. */
const DROP_MARGIN = 40;
/** 스크롤 영역의 위아래 끝에서 이 안에 들어오면 자동으로 스크롤한다. */
const SCROLL_EDGE = 96;
const MAX_SCROLL_STEP = 14;

function originOf(sections: TripSection[], place: TripPlace): PlaceTarget | null {
    for (const { key, places } of sections) {
        const index = places.indexOf(place);
        if (index >= 0) return { key, order: index + 1 };
    }
    return null;
}

/** 장소가 하나뿐이어도 알 수 있게 목록의 실제 열 수로 판단한다. */
function isSideBySide({ places }: TripSection): boolean {
    const row = places[0] && document.getElementById(tripPlaceId(places[0].tripPlaceId));
    if (!row?.parentElement) return false;
    return getComputedStyle(row.parentElement).gridTemplateColumns.split(" ").length > 1;
}

function targetAt(
    root: HTMLElement,
    scrollArea: Element,
    sections: TripSection[],
    place: TripPlace,
    { x, y }: Point,
): PlaceTarget | null {
    const area = root.getBoundingClientRect();
    if (x < area.left - DROP_MARGIN || x > area.right + DROP_MARGIN) return null;
    if (y > area.bottom + DROP_MARGIN) return null;
    // 스크롤로 가려진 일차는 화면에 없으므로, 보이는 영역 밖에 놓으면 고르지 않는다.
    const visible = visibleRange(scrollArea);
    if (y < visible.top || y > visible.bottom) return null;
    const rect = (id: string) => document.getElementById(id)?.getBoundingClientRect();
    const section = sections.findLast(
        ({ key }) => (rect(tripSectionId(key))?.top ?? Infinity) <= y,
    );
    if (!section) return null;
    const rows = section.places.map((other) => ({
        other,
        row: rect(tripPlaceId(other.tripPlaceId)),
    }));
    // 미정 장소는 넓은 화면에서 두 칸씩 놓이므로 같은 줄에서는 가로 위치로 앞뒤를 정한다.
    const sideBySide = isSideBySide(section);
    const centers = rows
        .filter(({ other }) => other !== place)
        .map(({ row }) => {
            // 접힌 일차에 놓으면 마지막에 넣는다.
            if (!row) return -Infinity;
            if (!sideBySide) return row.top + row.height / 2;
            const passed = y > row.bottom || (y >= row.top && x > row.left + row.width / 2);
            return passed ? -Infinity : Infinity;
        });
    return { key: section.key, order: dropOrder(centers, y) };
}

/** 넓은 화면은 일정 패널이, 좁은 화면은 페이지 전체가 스크롤된다. */
function scrollAreaOf(element: HTMLElement): Element | null {
    for (let parent = element.parentElement; parent; parent = parent.parentElement) {
        if (
            /auto|scroll/.test(getComputedStyle(parent).overflowY) &&
            parent.scrollHeight > parent.clientHeight &&
            parent !== document.body
        )
            return parent;
    }
    return document.scrollingElement;
}

/** 스크롤 영역에서 실제로 보이는 위아래 범위. 페이지는 고정된 상단 메뉴에 가려진 부분을 뺀다. */
function visibleRange(area: Element): { top: number; bottom: number } {
    if (area !== document.scrollingElement) return area.getBoundingClientRect();
    const header = document.querySelector(".site-header")?.getBoundingClientRect();
    return { top: header?.bottom ?? 0, bottom: window.innerHeight };
}

function scrollNearEdge(area: Element, y: number): void {
    const { top, bottom } = visibleRange(area);
    const depth = Math.max(0, y - (bottom - SCROLL_EDGE)) - Math.max(0, top + SCROLL_EDGE - y);
    if (depth === 0) return;
    const ratio = Math.max(-1, Math.min(1, depth / SCROLL_EDGE));
    area.scrollBy({ top: ratio * MAX_SCROLL_STEP, behavior: "instant" });
}

/** 손잡이를 끌거나 키보드로 장소의 일차와 순서를 고른다. 놓을 때 한 번만 onMove를 부른다. */
export function usePlaceDrag({ root, sections, disabled, onMove }: PlaceDragOptions) {
    const [drag, setDrag] = useState<PlaceDrag | null>(null);
    /** 마지막 옮기기의 결과. 저장된 자리나 취소 여부를 스크린 리더에 알리는 데 쓴다. */
    const [outcome, setOutcome] = useState<PlaceTarget | "cancelled" | null>(null);
    const stopPointer = useRef<(() => void) | null>(null);
    const refocus = useRef<number | null>(null);

    useEffect(() => () => stopPointer.current?.(), []);

    // 다른 일차로 옮기거나 실패해 되돌리면 손잡이가 새로 만들어지므로 키보드 포커스를 다시 맞춘다.
    useEffect(() => {
        if (refocus.current === null) return;
        const lost = !document.activeElement || document.activeElement === document.body;
        if (lost)
            document
                .getElementById(tripPlaceId(refocus.current))
                ?.querySelector<HTMLElement>("[data-place-handle]")
                ?.focus();
        else if (!document.activeElement?.closest(`#${tripPlaceId(refocus.current)}`))
            refocus.current = null;
    }, [sections]);

    function finish({ place, from }: PlaceDrag, target: PlaceTarget | null): void {
        setDrag(null);
        if (!target || isSameTarget(from, target)) return;
        // 실패는 호출한 쪽이 알리므로 저장된 뒤에만 옮겼다고 안내한다.
        void onMove(place, target).then((moved) => {
            if (moved) setOutcome(target);
        });
    }

    function startPointer(event: ReactPointerEvent<HTMLButtonElement>, place: TripPlace): void {
        const from = originOf(sections, place);
        const area = root.current && scrollAreaOf(root.current);
        if (disabled || event.button !== 0 || !event.isPrimary || !from || !area) return;
        const { pointerId } = event;
        const handle: HTMLButtonElement = event.currentTarget;
        const start = { x: event.clientX, y: event.clientY };
        const listeners = new AbortController();
        const { signal } = listeners;
        let point = start;
        let current: PlaceDrag | null = null;
        let frame = 0;

        stopPointer.current?.();
        refocus.current = null;
        handle.setPointerCapture(pointerId);

        const stop = () => {
            listeners.abort();
            cancelAnimationFrame(frame);
            stopPointer.current = null;
        };
        const cancel = () => {
            stop();
            setDrag(null);
        };
        const locate = () =>
            root.current ? targetAt(root.current, area, sections, place, point) : null;
        // 포인터가 멈춰 있어도 가장자리에서는 계속 스크롤하고, 스크롤로 바뀐 자리를 다시 찾는다.
        const track = () => {
            if (!current) return;
            scrollNearEdge(area, point.y);
            const target = locate();
            if (!isSameTarget(current.target, target)) {
                current = { ...current, target };
                setDrag(current);
            }
            frame = requestAnimationFrame(track);
        };

        stopPointer.current = stop;
        handle.addEventListener(
            "pointermove",
            (move) => {
                if (move.pointerId !== pointerId) return;
                point = { x: move.clientX, y: move.clientY };
                if (current || Math.hypot(point.x - start.x, point.y - start.y) < DRAG_THRESHOLD)
                    return;
                current = { place, from, target: from, start: point };
                setOutcome(null);
                setDrag(current);
                frame = requestAnimationFrame(track);
            },
            { signal },
        );
        handle.addEventListener(
            "pointerup",
            (up) => {
                if (up.pointerId !== pointerId) return;
                point = { x: up.clientX, y: up.clientY };
                stop();
                if (current) finish(current, locate());
            },
            { signal },
        );
        handle.addEventListener("pointercancel", cancel, { signal });
        handle.addEventListener("lostpointercapture", cancel, { signal });
        window.addEventListener(
            "keydown",
            (key) => {
                if (key.key !== "Escape" || !current) return;
                key.preventDefault();
                key.stopPropagation();
                cancel();
            },
            { signal, capture: true },
        );
    }

    // 포인터로 누른 click은 detail이 1 이상이다. Enter·Space와 스크린 리더의 누르기만 키보드 이동으로 쓴다.
    function toggleKeyboard(event: ReactMouseEvent, place: TripPlace): void {
        if (event.detail !== 0) return;
        if (drag) {
            refocus.current = drag.place.tripPlaceId;
            return finish(drag, drag.target);
        }
        const from = originOf(sections, place);
        if (disabled || !from) return;
        setOutcome(null);
        setDrag({ place, from, target: from, start: null });
    }

    function cancelKeyboard(): void {
        if (!drag || drag.start) return;
        setDrag(null);
        setOutcome("cancelled");
    }

    function stepKeyboard(event: ReactKeyboardEvent): void {
        if (!drag?.target || drag.start) return;
        if (event.key === "Escape") {
            event.preventDefault();
            event.stopPropagation();
            return cancelKeyboard();
        }
        if (event.key !== "ArrowUp" && event.key !== "ArrowDown") return;
        event.preventDefault();
        const step = event.key === "ArrowUp" ? -1 : 1;
        setDrag({
            ...drag,
            target: stepTarget(sections, drag.place.tripPlaceId, drag.target, step),
        });
    }

    return {
        drag,
        outcome,
        handleProps: (place: TripPlace) => ({
            onPointerDown: (event: ReactPointerEvent<HTMLButtonElement>) =>
                startPointer(event, place),
            onClick: (event: ReactMouseEvent) => toggleKeyboard(event, place),
            onKeyDown: stepKeyboard,
            onBlur: cancelKeyboard,
        }),
    };
}
