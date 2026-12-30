type Movable = { tripPlaceId: number; day: number | null };

/** 장소를 지정한 일차의 지정한 순서(1부터)로 옮긴 새 목록. 서버 목록처럼 일차순, 미정 마지막으로 나열한다. */
export function movePlaceTo<Place extends Movable>(
    places: Place[],
    placeId: number,
    day: number | null,
    order: number,
): Place[] {
    const moved = places.find((place) => place.tripPlaceId === placeId);
    if (!moved) return places;
    const others = places.filter((place) => place !== moved);
    const next = others.filter((place) => place.day === day)[order - 1];
    const index = next ? others.indexOf(next) : others.length;
    return others
        .toSpliced(index, 0, { ...moved, day })
        .sort((a, b) => (a.day ?? Infinity) - (b.day ?? Infinity) || 0);
}
