import type { components } from "@/api/generated/schema";

export type MyTrip = components["schemas"]["TripSummaryResponse"];
export type TripPlace = components["schemas"]["TripPlaceResponse"];
export type FoundPlace = components["schemas"]["PlaceSearchItemResponse"];
/** 검색해서 담는 장소의 출처. TOUR는 관광공사 장소, STORE는 음식점·카페 */
export type SearchedPlaceSource = FoundPlace["source"];
/** 지도 위의 한 지점. 회원이 직접 고른 위치나 지도의 중심에 쓴다. */
export type PickedLocation = { latitude: number; longitude: number };
