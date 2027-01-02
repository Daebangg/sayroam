const scenes = ["mountain", "coast", "city", "island"] as const;

/** 여행 상세의 배경 일러스트를 여행별로 고정한다. */
export function tripScene(tripId: number): (typeof scenes)[number] {
    return scenes[tripId % scenes.length] ?? "mountain";
}
