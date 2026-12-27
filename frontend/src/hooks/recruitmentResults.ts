import type { Candidate, CompanionRequest } from "./matching.types";

export const resultGroups = ["UNSENT", "RECEIVED", "SENT"] as const;
export type ResultGroup = (typeof resultGroups)[number];

export function resultGroup(
    status: Candidate["requestStatus"],
    direction: Candidate["direction"],
): ResultGroup | undefined {
    if (!status) return "UNSENT";
    if (status === "PENDING") return direction ?? undefined;
    if (direction === "SENT" && status === "REJECTED") return "SENT";
    return undefined;
}

export type MatchCounts = { count: number; received: number };

export function countMatches(candidates: Candidate[], archived: CompanionRequest[]): MatchCounts {
    // 모집 카드의 인원에는 추천과 양방향 대기 신청만 포함한다.
    let count = 0;
    let received = 0;
    for (const candidate of candidates) {
        if (!candidate.requestStatus) count++;
        else if (candidate.requestStatus === "PENDING" && candidate.direction) {
            count++;
            if (candidate.direction === "RECEIVED") received++;
        }
    }
    for (const request of archived) {
        if (request.status !== "PENDING") continue;
        count++;
        if (request.direction === "RECEIVED") received++;
    }
    return { count, received };
}

export type CompanionFilterValues = {
    startDate: string;
    endDate: string;
    gender: string;
    style: string;
    anyAge: boolean;
    ages: [number, number];
};

export const defaultFilters: CompanionFilterValues = {
    startDate: "",
    endDate: "",
    gender: "",
    style: "ALL",
    anyAge: true,
    ages: [20, 40],
};

export function matchesFilters(
    profile: CompanionRequest["candidate"],
    { startDate, endDate, gender, anyAge, ages, style }: CompanionFilterValues,
): boolean {
    if (!profile) return !startDate && !endDate && !gender && anyAge && style === "ALL";
    return (
        (!startDate || profile.endDate >= startDate) &&
        (!endDate || profile.startDate <= endDate) &&
        (!gender || profile.gender === gender) &&
        (anyAge || (profile.age !== null && profile.age >= ages[0] && profile.age <= ages[1])) &&
        (style === "ALL" || profile.travelStyleMatch?.category === style)
    );
}
