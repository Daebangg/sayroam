import type { components } from "@/api/generated/schema";

export type MyTrip = components["schemas"]["TripSummaryResponse"];
export type TripPlace = components["schemas"]["TripPlaceResponse"];
type SearchedPlace = components["schemas"]["PlaceSearchItemResponse"];
/** 검색해서 담는 장소의 출처. TOUR는 관광공사 장소, STORE는 음식점·카페 */
export type SearchedPlaceSource = "TOUR" | "STORE";
export type FoundPlace = SearchedPlace & { source: SearchedPlaceSource };
/** 지도에서 고른 위치. 이름은 회원이 직접 입력한다. */
export type PickedLocation = { latitude: number; longitude: number };
