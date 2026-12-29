import {
    useEffect,
    useEffectEvent,
    useRef,
    type ComponentPropsWithoutRef,
    type ReactNode,
} from "react";
import { useTranslation } from "react-i18next";
import { Button, DragPreview, Icon, Tooltip } from "@/components/ui";
import { formatDayDate } from "@/i18n/locale";
import type { TripPlace } from "@/hooks/trip.types";
import { isSameTarget } from "./placeTarget";
import { tripPlaceId, tripSectionId, type TripSection } from "./tripDays";
import { usePlaceDrag } from "./usePlaceDrag";

type TripItineraryProps = {
    sections: TripSection[];
    highlightedPlaceId: number | null;
    onFocusPlace: (placeId: number) => void;
    onDeletePlace: (place: TripPlace) => void;
    /** order는 놓은 뒤 그 일차에서의 순서(1부터)다. 원래 자리면 부르지 않는다. 옮겨졌으면 true를 돌려준다. */
    onMovePlace: (place: TripPlace, section: TripSection, order: number) => Promise<boolean>;
    /** 다른 변경을 저장하는 중이면 true. 삭제와 이동을 막는다. */
    changeDisabled: boolean;
    /** 화면에서 지금 읽고 있는 일차가 바뀌면 알린다. */
    onActiveChange: (key: string) => void;
    addingKey: string | null;
    onStartAdd: (key: string) => void;
    /** 장소를 추가 중인 일차에 띄우는 추가 상자 */
    addBox: ReactNode;
};

function PlacePin({ order, tone }: { order: number; tone: number | null }) {
    return (
        <span
            className={`trip-pin trip-place__pin ${tone === null ? "trip-pin--unscheduled" : `trip-pin--tone-${tone}`}`}
            aria-hidden="true"
        >
            <span>{order}</span>
        </span>
    );
}

function PlaceRow({
    place,
    order,
    tone,
    highlighted,
    onFocus,
    onDelete,
    changeDisabled,
    lifted,
    drop,
    handleProps,
}: {
    place: TripPlace;
    order: number;
    tone: number | null;
    highlighted: boolean;
    onFocus: () => void;
    onDelete: () => void;
    changeDisabled: boolean;
    /** 지금 옮기는 장소면 true */
    lifted: boolean;
    /** 옮기는 장소가 이 장소의 앞이나 뒤에 들어갈 때 표시한다. */
    drop: "before" | "after" | null;
    handleProps: ComponentPropsWithoutRef<"button">;
}) {
    const { t } = useTranslation();
    const category = t(`tripDetail.category.${place.category ?? "CUSTOM"}`);
    const detail = place.memo ?? place.address;
    return (
        <li
            id={tripPlaceId(place.tripPlaceId)}
            className={`trip-place-row${lifted ? " is-lifted" : ""}${drop ? ` is-drop-${drop}` : ""}`}
        >
            <Button
                {...handleProps}
                variant="plain"
                className="trip-place-row__handle"
                data-place-handle=""
                aria-label={t("tripDetail.movePlace", { name: place.name })}
                aria-pressed={lifted}
                aria-disabled={changeDisabled}
            >
                <Icon name="grip" />
            </Button>
            <Button
                variant="plain"
                className={`trip-place${highlighted ? " is-highlighted" : ""}`}
                aria-label={t("tripDetail.focusPlace", { name: place.name })}
                onClick={onFocus}
            >
                <PlacePin order={order} tone={tone} />
                <span className="trip-place__body">
                    <span className="trip-place__name">{place.name}</span>
                    <span className="trip-place__note">
                        {detail ? `${category} · ${detail}` : category}
                    </span>
                </span>
            </Button>
            <Tooltip content={t("tripDetail.delete")}>
                <Button
                    variant="ghost"
                    className="icon-button trip-place-row__delete"
                    aria-label={t("tripDetail.deletePlace", { name: place.name })}
                    disabled={changeDisabled}
                    onClick={onDelete}
                >
                    <Icon name="trash" variant="outline" />
                </Button>
            </Tooltip>
        </li>
    );
}

export function TripItinerary({
    sections,
    highlightedPlaceId,
    onFocusPlace,
    onDeletePlace,
    onMovePlace,
    changeDisabled,
    onActiveChange,
    addingKey,
    onStartAdd,
    addBox,
}: TripItineraryProps) {
    const { t, i18n } = useTranslation();
    const language = i18n.resolvedLanguage ?? "ko";
    const root = useRef<HTMLElement>(null);
    const notifyActive = useEffectEvent(onActiveChange);
    const { drag, outcome, handleProps } = usePlaceDrag({
        root,
        sections,
        disabled: changeDisabled,
        onMove: async (place, target) => {
            const section = sections.find(({ key }) => key === target.key);
            return section ? onMovePlace(place, section, target.order) : false;
        },
    });
    const drop = drag && !isSameTarget(drag.from, drag.target) ? drag.target : null;
    const dragOrigin = drag && sections.find(({ key }) => key === drag.from.key);

    // 키보드로 고른 자리가 화면 밖이면 보이게 한다.
    useEffect(() => {
        if (!drag || drag.start) return;
        const mark =
            root.current?.querySelector(
                ".is-drop-before, .is-drop-after, .is-drop-target .trip-day__empty",
            ) ?? root.current?.querySelector(".is-lifted");
        mark?.scrollIntoView({ block: "nearest" });
    }, [drag]);

    function announcement(): string {
        if (!drag && outcome === "cancelled") return t("tripDetail.moveCancelled");
        const target = drag ? drag.target : outcome;
        const section = sections.find(({ key }) => target !== "cancelled" && key === target?.key);
        if (drag?.start || !target || target === "cancelled" || !section) return "";
        const position = {
            section:
                section.day === null
                    ? t("tripDetail.unscheduled")
                    : t("tripDetail.dayTitle", { day: section.day }),
            order: target.order,
        };
        if (!drag) return t("tripDetail.moveDropped", position);
        const current = t("tripDetail.movePosition", position);
        return drop ? current : `${current} ${t("tripDetail.moveKeyboardHint")}`;
    }

    // 화면 위쪽 40% 안에 들어온 첫 일차를 지금 읽는 일차로 본다.
    useEffect(() => {
        const elements = [...(root.current?.querySelectorAll<HTMLElement>("[data-section]") ?? [])];
        const showing = new Set<string>();
        const observer = new IntersectionObserver(
            (entries) => {
                for (const entry of entries) {
                    const key = (entry.target as HTMLElement).dataset.section ?? "";
                    if (entry.isIntersecting) showing.add(key);
                    else showing.delete(key);
                }
                const first = elements.find((element) =>
                    showing.has(element.dataset.section ?? ""),
                );
                if (first?.dataset.section) notifyActive(first.dataset.section);
            },
            { rootMargin: "0px 0px -60% 0px" },
        );
        for (const element of elements) observer.observe(element);
        return () => observer.disconnect();
    }, [sections]);

    return (
        <section ref={root} className="trip-itinerary" aria-labelledby="trip-itinerary-title">
            <h2 id="trip-itinerary-title" tabIndex={-1}>
                {t("tripDetail.itinerary")}
            </h2>
            {sections.map((section) => {
                const unscheduled = section.day === null;
                const dropping = drop?.key === section.key;
                const others = dropping
                    ? section.places.filter((place) => place !== drag?.place)
                    : [];
                const next = dropping ? others[drop.order - 1] : undefined;
                const last = dropping && !next ? others.at(-1) : undefined;
                return (
                    <div
                        key={section.key}
                        id={tripSectionId(section.key)}
                        data-section={section.key}
                        className={`trip-day${unscheduled ? " trip-day--unscheduled" : ""}${dropping ? " is-drop-target" : ""}`}
                    >
                        <div className="trip-day__heading">
                            <h3>
                                {unscheduled
                                    ? t("tripDetail.unscheduled")
                                    : t("tripDetail.dayTitle", { day: section.day })}
                            </h3>
                            {section.date && <span>{formatDayDate(language, section.date)}</span>}
                        </div>
                        {section.places.length > 0 ? (
                            <ol className="trip-day__places">
                                {section.places.map((place, index) => (
                                    <PlaceRow
                                        key={place.tripPlaceId}
                                        place={place}
                                        order={index + 1}
                                        tone={section.tone}
                                        highlighted={place.tripPlaceId === highlightedPlaceId}
                                        onFocus={() => onFocusPlace(place.tripPlaceId)}
                                        onDelete={() => onDeletePlace(place)}
                                        changeDisabled={changeDisabled}
                                        lifted={place === drag?.place}
                                        drop={
                                            place === next
                                                ? "before"
                                                : place === last
                                                  ? "after"
                                                  : null
                                        }
                                        handleProps={handleProps(place)}
                                    />
                                ))}
                            </ol>
                        ) : (
                            <p className="trip-day__empty">
                                {t(
                                    unscheduled
                                        ? "tripDetail.unscheduledEmpty"
                                        : "tripDetail.emptyDay",
                                )}
                            </p>
                        )}
                        {addingKey === section.key ? (
                            addBox
                        ) : (
                            <Button
                                variant="plain"
                                className="trip-day__add"
                                onClick={() => onStartAdd(section.key)}
                            >
                                <Icon name="plus" variant="outline" />
                                {t("tripDetail.addPlace")}
                            </Button>
                        )}
                    </div>
                );
            })}
            <p className="visually-hidden" role="status">
                {announcement()}
            </p>
            {drag?.start && dragOrigin && (
                <DragPreview x={drag.start.x} y={drag.start.y}>
                    <PlacePin order={drag.from.order} tone={dragOrigin.tone} />
                    <span className="trip-place__name">{drag.place.name}</span>
                </DragPreview>
            )}
        </section>
    );
}
