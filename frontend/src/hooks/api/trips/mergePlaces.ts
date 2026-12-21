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

/** 이름이 검색어와 가까운 순서로 합친다. 가까운 정도가 같으면 한쪽이 묻히지 않게 번갈아 놓는다. */
export function mergePlaces(
    keyword: string,
    tour: readonly FoundPlace[],
    stores: readonly FoundPlace[],
): FoundPlace[] {
    const target = normalize(keyword);
    const byRank: FoundPlace[][] = [];
    for (let rank = 0; rank <= 3; rank += 1) {
        const matches = (place: FoundPlace) => matchRank(normalize(place.name), target) === rank;
        const left = tour.filter(matches);
        const right = stores.filter(matches);
        for (let index = 0; index < Math.max(left.length, right.length); index += 1)
            byRank.push([...left.slice(index, index + 1), ...right.slice(index, index + 1)]);
    }
    return byRank.flat();
}
