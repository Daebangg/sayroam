import assert from "node:assert/strict";
import test from "node:test";
import {
    dropOrder,
    isSameTarget,
    stepTarget,
} from "../src/components/features/travel/placeTarget.ts";
import { movePlaceTo } from "../src/hooks/api/trips/movePlaceTo.ts";

function place(tripPlaceId: number, day: number | null) {
    return {
        tripPlaceId,
        source: "CUSTOM" as const,
        name: `place-${tripPlaceId}`,
        category: null,
        address: null,
        latitude: 33.5,
        longitude: 126.5,
        day,
        memo: null,
        addedById: 1,
    };
}

function summary(places: ReturnType<typeof place>[]): string[] {
    return places.map(({ tripPlaceId, day }) => `${day ?? "-"}:${tripPlaceId}`);
}

test("같은 일차 안에서 앞뒤로 옮긴다", () => {
    const places = [place(1, 1), place(2, 1), place(3, 1)];
    assert.deepEqual(summary(movePlaceTo(places, 3, 1, 1)), ["1:3", "1:1", "1:2"]);
    assert.deepEqual(summary(movePlaceTo(places, 1, 1, 3)), ["1:2", "1:3", "1:1"]);
    assert.deepEqual(summary(movePlaceTo(places, 2, 1, 2)), summary(places));
});

test("다른 일차로 옮겨도 서버 목록과 같은 순서로 나열한다", () => {
    const places = [place(1, 1), place(2, 2), place(3, 2), place(4, null)];
    assert.deepEqual(summary(movePlaceTo(places, 1, 2, 2)), ["2:2", "2:1", "2:3", "-:4"]);
    assert.deepEqual(summary(movePlaceTo(places, 4, 1, 1)), ["1:4", "1:1", "2:2", "2:3"]);
    assert.deepEqual(summary(movePlaceTo(places, 2, null, 1)), ["1:1", "2:3", "-:2", "-:4"]);
    assert.deepEqual(summary(movePlaceTo(places, 2, 3, 1)), ["1:1", "2:3", "3:2", "-:4"]);
});

test("원래 목록은 바꾸지 않고 없는 장소면 그대로 돌려준다", () => {
    const places = [place(1, 1), place(2, 2)];
    movePlaceTo(places, 1, 2, 1);
    assert.deepEqual(summary(places), ["1:1", "2:2"]);
    assert.equal(movePlaceTo(places, 9, 2, 1), places);
});

test("포인터보다 위에 있는 장소 수로 놓을 순서를 정한다", () => {
    assert.equal(dropOrder([], 100), 1);
    assert.equal(dropOrder([50, 100, 150], 20), 1);
    assert.equal(dropOrder([50, 100, 150], 120), 3);
    assert.equal(dropOrder([50, 100, 150], 400), 4);
});

test("키보드로 한 자리씩 움직이고 일차 끝에서는 이웃 일차로 넘어간다", () => {
    const sections = [
        { key: "day-1", places: [place(1, 1), place(2, 1)] },
        { key: "day-2", places: [] },
        { key: "unscheduled", places: [place(3, null)] },
    ];
    const path = [{ key: "day-1", order: 1 }];
    for (let step = 0; step < 5; step += 1)
        path.push(stepTarget(sections, 1, path.at(-1) ?? { key: "", order: 0 }, 1));
    assert.deepEqual(path, [
        { key: "day-1", order: 1 },
        { key: "day-1", order: 2 },
        { key: "day-2", order: 1 },
        { key: "unscheduled", order: 1 },
        { key: "unscheduled", order: 2 },
        { key: "unscheduled", order: 2 },
    ]);
    assert.deepEqual(stepTarget(sections, 1, { key: "unscheduled", order: 1 }, -1), {
        key: "day-2",
        order: 1,
    });
    assert.deepEqual(stepTarget(sections, 1, { key: "day-2", order: 1 }, -1), {
        key: "day-1",
        order: 2,
    });
    assert.deepEqual(stepTarget(sections, 1, { key: "day-1", order: 1 }, -1), {
        key: "day-1",
        order: 1,
    });
});

test("놓을 자리가 없으면 같은 자리로 보지 않는다", () => {
    assert.equal(isSameTarget({ key: "day-1", order: 1 }, { key: "day-1", order: 1 }), true);
    assert.equal(isSameTarget({ key: "day-1", order: 1 }, { key: "day-1", order: 2 }), false);
    assert.equal(isSameTarget(null, { key: "day-1", order: 1 }), false);
});
