import { useEffect, useState } from "react";
import { api } from "@/api/api";
import type { FoundPlace, PickedLocation } from "../../trip.types";

export type PlaceSearchStatus = "idle" | "loading" | "ready" | "failed";

/** 검색어는 같고 중심만 바뀌면 새 결과가 올 때까지 loading이면서 이전 결과가 들어 있다. */
export type PlaceSearch = { places: FoundPlace[]; status: PlaceSearchStatus };

type Result = PickedLocation & { query: string; places: FoundPlace[]; failed: boolean };

const DEBOUNCE_MS = 300;
export const PLACE_QUERY_MAX_LENGTH = 100;

/** 입력과 지도가 멈춘 뒤 중심에서 가까운 장소를 검색하고, 검색어나 중심이 바뀌면 이전 요청을 취소한다. */
export function usePlaceSearch(query: string, center: PickedLocation): PlaceSearch {
    const keyword = query.trim();
    // 중심 객체가 새로 만들어져도 좌표가 같으면 다시 검색하지 않도록 값으로 비교한다.
    const { latitude, longitude } = center;
    const [result, setResult] = useState<Result | null>(null);

    useEffect(() => {
        if (!keyword) return;
        const controller = new AbortController();
        const timer = window.setTimeout(() => {
            const searched = { query: keyword, latitude, longitude };
            void api
                .call("searchPlaces", { params: { query: searched }, signal: controller.signal })
                .then(
                    ({ places }) => {
                        if (!controller.signal.aborted)
                            setResult({ ...searched, places, failed: false });
                    },
                    () => {
                        if (!controller.signal.aborted)
                            setResult({ ...searched, places: [], failed: true });
                    },
                );
        }, DEBOUNCE_MS);
        return () => {
            window.clearTimeout(timer);
            controller.abort();
        };
    }, [keyword, latitude, longitude]);

    if (!keyword) return { places: [], status: "idle" };
    if (result?.query !== keyword) return { places: [], status: "loading" };
    if (result.latitude !== latitude || result.longitude !== longitude)
        return { places: result.places, status: "loading" };
    return { places: result.places, status: result.failed ? "failed" : "ready" };
}
