import type { IconName } from "@/components/ui";
import type { TripPlace } from "@/hooks/trip.types";

const categoryIcons = {
    ATTRACTION: "place-attraction",
    CULTURE: "place-culture",
    ACTIVITY: "place-activity",
    LODGING: "place-lodging",
    SHOPPING: "place-shopping",
    RESTAURANT: "place-restaurant",
} as const satisfies Record<NonNullable<TripPlace["category"]>, IconName>;

/** 지도에서 직접 추가한 장소는 분류가 없으므로 위치 핀을 쓴다. */
export function placeCategoryIcon(category: TripPlace["category"]): IconName {
    return category === null ? "pin" : categoryIcons[category];
}
