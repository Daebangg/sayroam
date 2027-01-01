const scenes = ["mountain", "coast", "city", "island"] as const;

/** 여행 목록 카드와 여행 상세가 같은 여행에 같은 그림을 쓰게 한다. */
export function tripScene(tripId: number): (typeof scenes)[number] {
    return scenes[tripId % scenes.length] ?? "mountain";
}
