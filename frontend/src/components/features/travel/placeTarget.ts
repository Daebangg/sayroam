/** 장소를 놓을 자리. order는 놓은 뒤 그 일차에서의 순서(1부터)다. */
export type PlaceTarget = { key: string; order: number };

export function isSameTarget(a: PlaceTarget | null, b: PlaceTarget | null): boolean {
    return a?.key === b?.key && a?.order === b?.order;
}

/** 옮기는 장소를 뺀 나머지 장소의 세로 가운데 좌표로 놓을 순서를 정한다. */
export function dropOrder(centers: number[], y: number): number {
    return centers.filter((center) => center < y).length + 1;
}

/** 키보드로 한 자리 옮긴 위치. 일차의 처음이나 끝을 넘으면 이웃 일차로 가고, 더 갈 곳이 없으면 그대로다. */
export function stepTarget(
    sections: { key: string; places: { tripPlaceId: number }[] }[],
    placeId: number,
    target: PlaceTarget,
    step: 1 | -1,
): PlaceTarget {
    const slots = sections.flatMap(({ key, places }) => {
        const others = places.filter((place) => place.tripPlaceId !== placeId);
        return Array.from({ length: others.length + 1 }, (_, index) => ({ key, order: index + 1 }));
    });
    const current = slots.findIndex((slot) => isSameTarget(slot, target));
    return slots[current + step] ?? target;
}
