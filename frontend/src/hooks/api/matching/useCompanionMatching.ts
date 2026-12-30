import { notifyRoomChange } from "../chat/useRoomList";
import { useKoreanDate } from "./useKoreanDate";
import { useEffect, useMemo, useRef, useState } from "react";
import type { CandidateQuery, CandidateResult } from "@/hooks/matching.types";
import { ApiError } from "@/api/apiError";
import { api } from "@/api/api";
import type { components } from "@/api/generated/schema";

export const ACTIVE_RECRUITMENT_LIMIT = 3;

type MatchingErrorKey =
    | "matchingFlow.deleteFailed"
    | "matchingFlow.alreadyConfirmed"
    | "matchingFlow.cancellationUnavailable"
    | "matchingFlow.expiredHint"
    | "matchingFlow.saveError"
    | "matchingFlow.activeLimit"
    | "matchingFlow.travelStyleRequired"
    | "matchingFlow.resumeDestinationRequired"
    | "matchingFlow.resumeDestinationUnavailable"
    | "matchingFlow.catalogError";

const errorKeys: Readonly<Record<string, MatchingErrorKey>> = {
    COMPANION_CANCELLATION_UNAVAILABLE: "matchingFlow.cancellationUnavailable",
    COMPANION_PERIOD_ENDED: "matchingFlow.cancellationUnavailable",
    COMPANION_SEARCH_EXPIRED: "matchingFlow.expiredHint",
    COMPANION_SEARCH_LIMIT_EXCEEDED: "matchingFlow.activeLimit",
    TRAVEL_STYLE_REQUIRED: "matchingFlow.travelStyleRequired",
    COMPANION_SEARCH_DESTINATION_REQUIRED: "matchingFlow.resumeDestinationRequired",
    DESTINATION_NOT_FOUND: "matchingFlow.resumeDestinationUnavailable",
    DESTINATION_UNAVAILABLE: "matchingFlow.resumeDestinationUnavailable",
    DESTINATION_INACTIVE: "matchingFlow.resumeDestinationUnavailable",
};

type Schemas = components["schemas"];
export type MatchingConditions = Schemas["SaveCompanionSearchRequest"];

export function useCompanionMatching(userId: number | undefined, onAlreadyConfirmed: () => void) {
    const [destinations, setDestinations] = useState<Schemas["DestinationSummary"][]>([]);
    const today = useKoreanDate();
    const [savedSearches, setSearches] = useState<Schemas["CompanionSearchResponse"][]>([]);
    const [travelStyle, setTravelStyle] = useState<Schemas["TravelStyleResponse"]["items"]>([]);
    const [candidates, setCandidates] = useState<CandidateResult | null>(null);
    const [busy, setBusy] = useState(false);
    const [failed, setFailed] = useState(false);
    const [errorKey, setErrorKey] = useState<MatchingErrorKey>("matchingFlow.saveError");
    const failureReason = useRef<MatchingErrorKey>("matchingFlow.saveError");
    const [catalogFailed, setCatalogFailed] = useState(false);
    const [catalogLoading, setCatalogLoading] = useState(userId !== undefined);
    const [revision, setRevision] = useState(0);
    const pending = useRef<AbortController | null>(null);
    const locked = useRef(false);

    useEffect(() => {
        const controller = new AbortController();
        if (userId !== undefined) {
            void Promise.all([
                api.call("listDestinations", { signal: controller.signal }),
                api.call("listMyCompanionSearches", { signal: controller.signal }),
                api.call("getMyTravelStyle", { signal: controller.signal }),
            ])
                .then(([catalog, mine, style]) => {
                    if (controller.signal.aborted) return;
                    setDestinations(catalog.destinations);
                    setSearches(mine.searches);
                    setTravelStyle(style.items);
                })
                .catch(() => {
                    if (!controller.signal.aborted) setCatalogFailed(true);
                })
                .finally(() => {
                    if (!controller.signal.aborted) setCatalogLoading(false);
                });
        }
        return () => {
            controller.abort();
            pending.current?.abort();
            locked.current = false;
        };
    }, [userId, revision]);

    function reload() {
        setFailed(false);
        setCatalogFailed(false);
        setCatalogLoading(userId !== undefined);
        setRevision((value) => value + 1);
    }

    async function run(
        action: (signal: AbortSignal) => Promise<void>,
        fallback: MatchingErrorKey = "matchingFlow.saveError",
    ): Promise<boolean> {
        if (locked.current) return false;
        locked.current = true;
        pending.current?.abort();
        const controller = new AbortController();
        pending.current = controller;
        setBusy(true);
        setFailed(false);
        try {
            await action(controller.signal);
            return !controller.signal.aborted;
        } catch (error) {
            if (!controller.signal.aborted) {
                if (
                    error instanceof ApiError &&
                    error.status === 409 &&
                    error.problem?.code === "COMPANION_SEARCH_CONFIRMED"
                ) {
                    failureReason.current = "matchingFlow.alreadyConfirmed";
                    onAlreadyConfirmed();
                    reload();
                    return false;
                }
                setFailed(true);
                failureReason.current =
                    error instanceof ApiError
                        ? (errorKeys[error.problem?.code ?? ""] ?? fallback)
                        : fallback;
                setErrorKey(failureReason.current);
                if (
                    error instanceof ApiError &&
                    (error.problem?.code === "COMPANION_SEARCH_LIMIT_EXCEEDED" ||
                        error.problem?.code === "COMPANION_SEARCH_EXPIRED" ||
                        error.problem?.code === "COMPANION_SEARCH_NOT_ENDED" ||
                        error.problem?.code === "COMPANION_SEARCH_NOT_FOUND")
                ) {
                    try {
                        const mine = await api.call("listMyCompanionSearches", {
                            signal: controller.signal,
                        });
                        if (!controller.signal.aborted) setSearches(mine.searches);
                    } catch {
                        /* Preserve the existing list when reconciliation is unavailable. */
                    }
                }
            }
            return false;
        } finally {
            if (pending.current === controller) {
                locked.current = false;
                setBusy(false);
            }
        }
    }

    const searches = useMemo(
        () =>
            savedSearches.map((post) =>
                (post.status === "ACTIVE" || post.status === "CLOSED") && post.endDate < today
                    ? { ...post, status: "EXPIRED" as const, matchingStatus: "SKIPPED" as const }
                    : post,
            ),
        [savedSearches, today],
    );
    const activeCount = searches.filter((search) => search.status === "ACTIVE").length;
    const limitReached = activeCount >= ACTIVE_RECRUITMENT_LIMIT;
    const canCreate = !catalogLoading && !catalogFailed && userId !== undefined && !limitReached;
    function denyCreate(): Promise<boolean> {
        setFailed(true);
        failureReason.current = limitReached
            ? "matchingFlow.activeLimit"
            : "matchingFlow.catalogError";
        setErrorKey(failureReason.current);
        return Promise.resolve(false);
    }
    function changeStatus(
        searchId: number,
        status: Schemas["CompanionSearchStatus"],
    ): Promise<boolean> {
        if (status === "ACTIVE" && !canCreate) return denyCreate();
        return run(async (signal) => {
            const response = await api.call("closeCompanionSearch", {
                params: { path: { searchId } },
                body: { status },
                signal,
            });
            if (!signal.aborted)
                setSearches((values) =>
                    values.map((value) => (value.id === searchId ? response : value)),
                );
        });
    }
    return {
        getFailureReason: () => failureReason.current,
        today,
        activeCount,
        limitReached,
        canCreate,
        errorKey,
        travelStyle,
        candidates,
        clearCandidates: () => {
            setCandidates(null);
            setFailed(false);
        },
        preview: (query: CandidateQuery) =>
            run(async (signal) => {
                const response = await api.call("previewCompanionCandidates", {
                    params: { query },
                    signal,
                });
                if (!signal.aborted) setCandidates(response);
            }),
        destinations,
        searches,
        busy,
        failed,
        catalogFailed,
        catalogLoading,
        reload,
        save: async (body: MatchingConditions, searchId?: number) => {
            if (searchId === undefined && !canCreate) {
                await denyCreate();
                return undefined;
            }
            let saved: Schemas["CompanionSearchResponse"] | undefined;
            const ok = await run(async (signal) => {
                const response =
                    searchId === undefined
                        ? await api.call("createCompanionSearch", { body, signal })
                        : await api.call("updateCompanionSearch", {
                              params: { path: { searchId } },
                              body,
                              signal,
                          });
                if (!signal.aborted) {
                    saved = response;
                    setSearches((values) => [
                        response,
                        ...values.filter((value) => value.id !== response.id),
                    ]);
                }
            });
            return ok ? saved : undefined;
        },
        async cancelMatch(requestId: number) {
            const ok = await run(async (signal) => {
                const result = await api.call("cancelCompanionMatch", {
                    params: { path: { requestId } },
                    signal,
                });
                if (result.status !== "CANCELLED" || result.requestId !== requestId)
                    throw new Error("Unexpected cancellation response");
                if (!signal.aborted) notifyRoomChange();
            });
            if (ok || failureReason.current === "matchingFlow.cancellationUnavailable") reload();
            return ok;
        },
        remove: (searchId: number) =>
            run(async (signal) => {
                await api.call("deleteCompanionSearch", { params: { path: { searchId } }, signal });
                if (!signal.aborted)
                    setSearches((values) => values.filter((post) => post.id !== searchId));
            }, "matchingFlow.deleteFailed"),
        close: (searchId: number) => changeStatus(searchId, "CLOSED"),
        resume: (searchId: number) => changeStatus(searchId, "ACTIVE"),
    };
}
