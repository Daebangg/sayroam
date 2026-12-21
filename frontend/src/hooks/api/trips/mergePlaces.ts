import type { FoundPlace } from "../../trip.types";

function normalize(value: string): string {
    return value.replace(/\s+/g, "").toLowerCase();
}

/** 0 이름이 같음, 1 검색어로 시작, 2 검색어 포함, 3 지역·업종 등으로 찾음 */
function matchRank(name: string, keyword: string): number {
    if (name === keyword) return 0;
    if (name.startsWith(keyword)) return 1;
    return name.includes(keyword) ? 2 : 3;
}

/** 이름과 주소가 같으면 같은 장소로 본다. 주소가 없으면 같은 곳인지 알 수 없어 null을 준다. */
function placeKey(place: FoundPlace): string | null {
    return place.address ? `${normalize(place.name)}|${normalize(place.address)}` : null;
}

/** 관광공사 결과에 이미 있는 가게를 뺀다. */
function withoutDuplicates(
    tour: readonly FoundPlace[],
    stores: readonly FoundPlace[],
): FoundPlace[] {
    const tourKeys = new Set(tour.map(placeKey));
    return stores.filter((store) => {
        const key = placeKey(store);
        return key === null || !tourKeys.has(key);
    });
}

/** 이름이 검색어와 가까운 순서로 합친다. 가까운 정도가 같으면 한쪽이 묻히지 않게 번갈아 놓는다. */
export function mergePlaces(
    keyword: string,
    tour: readonly FoundPlace[],
    stores: readonly FoundPlace[],
): FoundPlace[] {
    const target = normalize(keyword);
    const uniqueStores = withoutDuplicates(tour, stores);
    const byRank: FoundPlace[][] = [];
    for (let rank = 0; rank <= 3; rank += 1) {
        const matches = (place: FoundPlace) => matchRank(normalize(place.name), target) === rank;
        const left = tour.filter(matches);
        const right = uniqueStores.filter(matches);
        for (let index = 0; index < Math.max(left.length, right.length); index += 1)
            byRank.push([...left.slice(index, index + 1), ...right.slice(index, index + 1)]);
    }
    return byRank.flat();
}
