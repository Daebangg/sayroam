import { useEffect, useEffectEvent, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { Button, Icon, type IconName, Spinner, TextField } from "@/components/ui";
import type { FoundPlace, PickedLocation } from "@/hooks/trip.types";

export type PlaceSearchState = {
    places: FoundPlace[];
    status: "idle" | "loading" | "ready" | "failed";
};

type PlaceAddBoxProps = {
    query: string;
    queryMaxLength: number;
    nameMaxLength: number;
    onQueryChange: (query: string) => void;
    search: PlaceSearchState;
    adding: boolean;
    onAddPlace: (place: FoundPlace) => void;
    picking: boolean;
    picked: PickedLocation | null;
    onStartPicking: () => void;
    onCancelPicking: () => void;
    onAddCustom: (name: string) => void;
    onClose: () => void;
};

function isInMap(target: EventTarget | null): boolean {
    return target instanceof Element && target.closest(".trip-map") !== null;
}

const categoryIcons = {
    ATTRACTION: "place-attraction",
    CULTURE: "place-culture",
    ACTIVITY: "place-activity",
    LODGING: "place-lodging",
    SHOPPING: "place-shopping",
    RESTAURANT: "place-restaurant",
} as const satisfies Record<FoundPlace["category"], IconName>;

// 사진과 카테고리 아이콘이 같은 크기의 자리를 차지해, 사진을 불러오거나 실패해도 줄이 움직이지 않는다.
function PlaceThumbnail({
    url,
    category,
}: {
    url: string | null;
    category: FoundPlace["category"];
}) {
    const [failed, setFailed] = useState(false);
    if (!url || failed) {
        return <Icon name={categoryIcons[category]} className="place-add-box__thumbnail" />;
    }
    return (
        <img
            className="place-add-box__thumbnail"
            src={url}
            alt=""
            loading="lazy"
            decoding="async"
            onError={() => setFailed(true)}
        />
    );
}

export function PlaceAddBox({
    query,
    queryMaxLength,
    nameMaxLength,
    onQueryChange,
    search,
    adding,
    onAddPlace,
    picking,
    picked,
    onStartPicking,
    onCancelPicking,
    onAddCustom,
    onClose,
}: PlaceAddBoxProps) {
    const { t } = useTranslation();
    const [name, setName] = useState("");
    const root = useRef<HTMLDivElement>(null);
    const close = useEffectEvent(onClose);

    // 지도를 포함해 상자 바깥을 누르면 닫는다. 지도에서 위치를 고르는 중에는 어디를 눌러도 닫지 않는다.
    // 끌어서 스크롤할 때는 닫히지 않게 click에서 닫고, 상자에서 글자를 끌어 선택하다
    // 바깥에서 손을 뗀 click과 구분하려고 누르기 시작한 곳도 함께 확인한다.
    useEffect(() => {
        if (picking) return;
        let pressedOutside = false;
        function isOutside(target: EventTarget | null): boolean {
            return target instanceof Node && !root.current?.contains(target);
        }
        function rememberPress(event: PointerEvent) {
            pressedOutside = isOutside(event.target);
        }
        function closeOutside(event: MouseEvent) {
            if (pressedOutside && isOutside(event.target)) close();
            pressedOutside = false;
        }
        // React가 클릭을 처리하며 누른 요소를 없애기 전에 판정하도록 캡처 단계에서 듣는다.
        document.addEventListener("pointerdown", rememberPress, true);
        document.addEventListener("click", closeOutside, true);
        return () => {
            document.removeEventListener("pointerdown", rememberPress, true);
            document.removeEventListener("click", closeOutside, true);
        };
    }, [picking]);

    // 지도에서 위치를 고르면 포커스가 상자를 떠나므로, 지도나 문서에 포커스가 있어도 Escape로 닫는다.
    useEffect(() => {
        function closeOnEscape(event: KeyboardEvent) {
            if (event.key !== "Escape" || !(event.target instanceof Node)) return;
            const inside = root.current?.contains(event.target);
            if (inside || event.target === document.body || isInMap(event.target)) close();
        }
        document.addEventListener("keydown", closeOnEscape);
        return () => document.removeEventListener("keydown", closeOnEscape);
    }, []);

    return (
        <div ref={root} className="place-add-box">
            <div className="place-add-box__search">
                <Icon name="search" variant="outline" />
                <TextField
                    label={t("tripDetail.searchLabel")}
                    placeholder={t("tripDetail.searchPlaceholder")}
                    value={query}
                    maxLength={queryMaxLength}
                    autoFocus
                    onChange={(event) => onQueryChange(event.currentTarget.value)}
                />
            </div>
            {search.status === "loading" && <Spinner label={t("tripDetail.searching")} />}
            {search.status === "failed" && (
                <p className="place-add-box__message" role="alert">
                    {t("tripDetail.searchFailed")}
                </p>
            )}
            {search.status === "ready" && search.places.length === 0 && (
                <p className="place-add-box__message" role="status">
                    {t("tripDetail.noResults")}
                </p>
            )}
            {search.places.length > 0 && (
                <ul className="place-add-box__results" aria-label={t("tripDetail.searchLabel")}>
                    {search.places.map((place) => (
                        <li key={`${place.source}-${place.sourceId}`}>
                            <Button
                                variant="plain"
                                className="place-add-box__result"
                                disabled={adding}
                                onClick={() => onAddPlace(place)}
                            >
                                <PlaceThumbnail
                                    url={place.thumbnailUrl}
                                    category={place.category}
                                />
                                <span>
                                    <strong>{place.name}</strong>
                                    <span>
                                        {[t(`tripDetail.category.${place.category}`), place.address]
                                            .filter(Boolean)
                                            .join(" · ")}
                                    </span>
                                </span>
                            </Button>
                        </li>
                    ))}
                </ul>
            )}
            <div className="place-add-box__custom">
                {picking ? (
                    <>
                        <p className="place-add-box__message" role="status">
                            {picked ? t("tripDetail.picked") : t("tripDetail.pickHint")}
                        </p>
                        {picked && (
                            <form
                                className="place-add-box__custom-form"
                                onSubmit={(event) => {
                                    event.preventDefault();
                                    if (name.trim()) onAddCustom(name.trim());
                                }}
                            >
                                <TextField
                                    label={t("tripDetail.customName")}
                                    placeholder={t("tripDetail.customNamePlaceholder")}
                                    value={name}
                                    maxLength={nameMaxLength}
                                    required
                                    autoFocus
                                    onChange={(event) => setName(event.currentTarget.value)}
                                />
                                <Button type="submit" loading={adding} disabled={!name.trim()}>
                                    {t("tripDetail.addCustom")}
                                </Button>
                            </form>
                        )}
                        <Button variant="ghost" onClick={onCancelPicking}>
                            {t("tripDetail.pickCancel")}
                        </Button>
                    </>
                ) : (
                    <Button variant="ghost" onClick={onStartPicking}>
                        <Icon name="pin" variant="outline" />
                        {t("tripDetail.pickOnMap")}
                    </Button>
                )}
            </div>
        </div>
    );
}
