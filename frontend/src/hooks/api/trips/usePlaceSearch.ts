import { useEffect, useState } from "react";
import { api } from "@/api/api";
import type { FoundPlace } from "../../trip.types";
import { mergePlaces } from "./mergePlaces";

export type PlaceSearchStatus = "idle" | "loading" | "ready" | "failed";

export type PlaceSearch = {
    places: FoundPlace[];
    status: PlaceSearchStatus;
    /** 두 검색 중 하나만 실패해 일부 결과만 있으면 true */
    partial: boolean;
    /** 음식점·카페를 찾을 만큼 긴 단어가 없으면 true */
    storeQueryTooShort: boolean;
};

type Result = Pick<PlaceSearch, "places" | "partial"> & { query: string; failed: boolean };

const DEBOUNCE_MS = 300;
export const PLACE_QUERY_MAX_LENGTH = 100;
/** 서버는 이보다 짧은 단어를 빼고 가게를 찾는다. */
const STORE_WORD_MIN_LENGTH = 2;
/** 가게 검색이 끝나지 않아도 관광공사 결과를 볼 수 있게, 이 시간이 지나면 실패로 본다. */
const STORE_SEARCH_TIMEOUT_MS = 10_000;

function hasStoreWord(keyword: string): boolean {
    return keyword.split(/[\s"]+/).some((word) => word.length >= STORE_WORD_MIN_LENGTH);
}

async function searchTour(query: string, signal: AbortSignal): Promise<FoundPlace[]> {
    const response = await api.call("searchPlaces", { params: { query: { query } }, signal });
    return response.places.map((place) => ({ ...place, source: "TOUR" }));
}

async function searchStores(
    query: string,
    destinationId: number,
    signal: AbortSignal,
): Promise<FoundPlace[]> {
    if (!hasStoreWord(query)) return [];
    const response = await api.call("searchStores", {
        params: { query: { query, destinationId } },
        signal: AbortSignal.any([signal, AbortSignal.timeout(STORE_SEARCH_TIMEOUT_MS)]),
    });
    return response.stores.map((place) => ({ ...place, source: "STORE" }));
}

/**
 * 입력이 멈춘 뒤 관광공사 장소와 음식점·카페를 함께 검색하고, 새 입력이 오면 이전 요청을 취소한다.
 * 늦게 온 결과가 끼어들어 누르려던 항목이 밀리지 않게 두 검색이 모두 끝난 뒤 한 번에 보여 준다.
 */
export function usePlaceSearch(query: string, destinationId: number): PlaceSearch {
    const keyword = query.trim();
    const [result, setResult] = useState<Result | null>(null);

    useEffect(() => {
        if (!keyword) return;
        const controller = new AbortController();
        const timer = window.setTimeout(() => {
            void Promise.allSettled([
                searchTour(keyword, controller.signal),
                searchStores(keyword, destinationId, controller.signal),
            ]).then(([tour, stores]) => {
                if (controller.signal.aborted) return;
                const places = mergePlaces(
                    keyword,
                    tour.status === "fulfilled" ? tour.value : [],
                    stores.status === "fulfilled" ? stores.value : [],
                );
                const incomplete = tour.status === "rejected" || stores.status === "rejected";
                // 보여 줄 결과가 없는데 실패한 검색이 있으면 "결과 없음"으로 알리지 않는다.
                const failed = incomplete && places.length === 0;
                setResult({ query: keyword, places, partial: incomplete && !failed, failed });
            });
        }, DEBOUNCE_MS);
        return () => {
            window.clearTimeout(timer);
            controller.abort();
        };
    }, [keyword, destinationId]);

    const storeQueryTooShort = keyword !== "" && !hasStoreWord(keyword);
    if (!keyword) return { places: [], status: "idle", partial: false, storeQueryTooShort };
    if (result?.query !== keyword)
        return { places: [], status: "loading", partial: false, storeQueryTooShort };
    return {
        places: result.places,
        status: result.failed ? "failed" : "ready",
        partial: result.partial,
        storeQueryTooShort,
    };
}
