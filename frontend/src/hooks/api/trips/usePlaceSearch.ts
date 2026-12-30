import { useEffect, useEffectEvent, useState } from "react";
import { api } from "@/api/api";
import type { FoundPlace, PickedLocation } from "../../trip.types";

export type PlaceSearchStatus = "idle" | "loading" | "ready" | "failed";

export type PlaceSearch = { places: FoundPlace[]; status: PlaceSearchStatus };

type Result = { query: string; places: FoundPlace[]; failed: boolean };

const DEBOUNCE_MS = 300;
export const PLACE_QUERY_MAX_LENGTH = 100;

/** 입력이 멈춘 순간의 중심에서 가까운 장소를 검색한다. 중심만 바뀌면 다시 검색하지 않는다. */
export function usePlaceSearch(query: string, center: PickedLocation): PlaceSearch {
    const keyword = query.trim();
    const currentCenter = useEffectEvent(() => center);
    const [result, setResult] = useState<Result | null>(null);

    useEffect(() => {
        if (!keyword) return;
        const controller = new AbortController();
        const timer = window.setTimeout(() => {
            const { latitude, longitude } = currentCenter();
            void api
                .call("searchPlaces", {
                    params: { query: { query: keyword, latitude, longitude } },
                    signal: controller.signal,
                })
                .then(
                    ({ places }) => {
                        if (!controller.signal.aborted)
                            setResult({ query: keyword, places, failed: false });
                    },
                    () => {
                        if (!controller.signal.aborted)
                            setResult({ query: keyword, places: [], failed: true });
                    },
                );
        }, DEBOUNCE_MS);
        return () => {
            window.clearTimeout(timer);
            controller.abort();
            // 상자를 다시 열어 같은 말을 찾을 때 다른 자리의 옛 결과를 보여 주지 않는다.
            setResult(null);
        };
    }, [keyword]);

    if (!keyword) return { places: [], status: "idle" };
    if (result?.query !== keyword) return { places: [], status: "loading" };
    return { places: result.places, status: result.failed ? "failed" : "ready" };
}
