import { useEffect, useEffectEvent, useRef, useState } from "react";
import { api } from "@/api/api";
import { ApiError } from "@/api/apiError";
import type {
    CandidateResult,
    CompanionRequest,
    MatchingRegistration,
    RequestDecision,
} from "@/hooks/matching.types";

import { profileStyleCodes } from "@/data/profileStyle";
import { countMatches, type MatchCounts } from "@/hooks/recruitmentResults";
import { koreanDate, useKoreanDate } from "./useKoreanDate";
import { pollWhileVisible } from "./pollWhileVisible";
import { useRequestMutation, useCompanionResponse } from "./useCompanionRequests";

const SEARCH_DELAY_MS = 8_000;

// 이전 모집 중 여행 스타일 답변이 없는 글은 일정순으로 조회한다.
function candidateSort(post: MatchingRegistration) {
    const complete = Object.values(profileStyleCodes).every((code) => {
        const score = post.travelStyle[code];
        return score !== undefined && Number.isInteger(score) && score >= 1 && score <= 5;
    });
    return complete ? "STYLE" : "OVERLAP";
}

async function readCandidates(
    searchId: number,
    sort: ReturnType<typeof candidateSort>,
    today: string,
    signal: AbortSignal,
) {
    const candidates = new Map<number, CandidateResult["candidates"][number]>();
    for (let page = 0; ; page++) {
        const result = await api.call("listCompanionCandidates", {
            params: { path: { searchId }, query: { page, size: 100, sort } },
            signal,
        });
        signal.throwIfAborted();
        for (const candidate of result.candidates) {
            if (candidate.overlapEndDate >= today) candidates.set(candidate.searchId, candidate);
        }
        if (!result.hasNext || result.candidates.length === 0) break;
    }
    return candidates;
}

function mergeRequests(
    candidates: Map<number, CandidateResult["candidates"][number]>,
    history: CompanionRequest[],
) {
    const archived = history.filter((request) => !candidates.has(request.candidateSearchId));
    for (const request of history) {
        const candidate = candidates.get(request.candidateSearchId);
        if (candidate) {
            // 이력의 식별 정보를 사용하되 같은 요청의 최종 상태는 대기로 되돌리지 않는다.
            const finalCandidateStatus =
                candidate.requestId === request.requestId &&
                candidate.requestStatus &&
                candidate.requestStatus !== "PENDING"
                    ? candidate.requestStatus
                    : undefined;
            candidates.set(candidate.searchId, {
                ...candidate,
                requestStatus:
                    request.status === "CANCELLED"
                        ? request.status
                        : (finalCandidateStatus ?? request.status),
                expirationReason:
                    finalCandidateStatus === "EXPIRED"
                        ? (candidate.expirationReason ?? request.expirationReason)
                        : request.expirationReason,
                direction: request.direction,
                requestId: request.requestId,
                canRequest: false,
            });
        }
    }
    return archived;
}

type ResultState =
    | { phase: "searching" | "delayed" | "unavailable" | "offline" | "error" }
    | {
          phase: "loaded";
          candidates: CandidateResult["candidates"];
          archived: CompanionRequest[];
          historyUnavailable: boolean;
      };

export function useRecruitmentResults(
    post: MatchingRegistration,
    waitForJob: boolean,
    reloadPost: () => void,
    onAccepted: (request: CompanionRequest) => void,
) {
    const { id: searchId, matchingRevision: revision } = post;
    const sort = candidateSort(post);
    const includeCandidates = canCheckMatches(post);
    const confirmed = post.status === "CONFIRMED";
    const today = useKoreanDate();
    const [state, setState] = useState<ResultState>({ phase: "searching" });
    const [attempt, setAttempt] = useState(0);
    const mutation = useRequestMutation<number>();
    const responseMutation = useCompanionResponse();
    const generation = useRef(0);
    const syncRevision = useEffectEvent(reloadPost);
    useEffect(() => {
        if (!waitForJob || state.phase !== "searching") return;
        const timer = window.setTimeout(() => {
            setState((current) => (current.phase === "searching" ? { phase: "delayed" } : current));
        }, SEARCH_DELAY_MS);
        return () => window.clearTimeout(timer);
    }, [waitForJob, state.phase, attempt]);
    useEffect(() => {
        const started = Date.now();
        return pollWhileVisible(
            async (signal) => {
                const readGeneration = generation.current;
                try {
                    setState((current) =>
                        current.phase === "offline" ? { phase: "searching" } : current,
                    );
                    if (includeCandidates) {
                        const status = await api.call("getCompanionMatchingStatus", {
                            params: { path: { searchId } },
                            signal,
                        });
                        if (signal.aborted) return null;
                        if (revision !== undefined && status.matchingRevision !== revision) {
                            syncRevision();
                            return null;
                        }
                        if (status.status === "SKIPPED") {
                            syncRevision();
                            return null;
                        }
                        if (
                            waitForJob &&
                            (status.status === "PENDING" ||
                                status.status === "PROCESSING" ||
                                status.status === "RETRY")
                        ) {
                            const delayed =
                                status.status === "RETRY" ||
                                Date.now() - started >= SEARCH_DELAY_MS;
                            setState({ phase: delayed ? "delayed" : "searching" });
                            return delayed ? 10000 : 2000;
                        }
                    }
                    const [candidateResult, historyResult] = await Promise.allSettled([
                        includeCandidates
                            ? readCandidates(searchId, sort, today, signal)
                            : Promise.resolve(
                                  new Map<number, CandidateResult["candidates"][number]>(),
                              ),
                        api.call("listCompanionRequests", {
                            params: { path: { searchId } },
                            signal,
                        }),
                    ]);
                    if (signal.aborted) return null;
                    if (readGeneration !== generation.current) return null;
                    if (
                        includeCandidates &&
                        historyResult.status === "fulfilled" &&
                        historyResult.value.some(
                            (r) => r.status === "ACCEPTED" && r.roomId !== null,
                        )
                    ) {
                        syncRevision();
                        return null;
                    }
                    if (candidateResult.status === "rejected") throw candidateResult.reason;
                    const candidates = candidateResult.value;
                    if (historyResult.status === "rejected") {
                        if (!includeCandidates || candidates.size === 0) throw historyResult.reason;
                        setState({
                            phase: "loaded",
                            candidates: [...candidates.values()],
                            archived: [],
                            historyUnavailable: true,
                        });
                        return null;
                    }
                    const history = historyResult.value;
                    if (
                        confirmed &&
                        history.some((r) => r.status === "CANCELLED") &&
                        !history.some((r) => r.status === "ACCEPTED")
                    ) {
                        syncRevision();
                        return null;
                    }
                    const archived = mergeRequests(candidates, history);
                    setState({
                        phase: "loaded",
                        candidates: [...candidates.values()],
                        archived,
                        historyUnavailable: false,
                    });
                    return 15000;
                } catch (error) {
                    if (!signal.aborted && readGeneration === generation.current)
                        setState({
                            phase:
                                error instanceof ApiError && [404, 409].includes(error.status ?? 0)
                                    ? "unavailable"
                                    : "error",
                        });
                }
                return null;
            },
            () => setState({ phase: "offline" }),
        );
    }, [searchId, revision, sort, waitForJob, attempt, includeCandidates, confirmed, today]);
    return {
        state,
        busyId: mutation.busyKey,
        responseBusyId: responseMutation.busyKey,
        responseUncertain: responseMutation.uncertain,
        async respond(requestId: number, status: RequestDecision) {
            if (confirmed || state.phase !== "loaded" || state.historyUnavailable) return false;
            const result = await responseMutation.respond(requestId, status);
            if (!result) return false;
            generation.current++;
            if (result.status === "ACCEPTED") {
                onAccepted(result);
                reloadPost();
                return true;
            }
            setState((current) =>
                current.phase !== "loaded"
                    ? current
                    : {
                          ...current,
                          candidates: current.candidates.map((candidate) =>
                              candidate.requestId === requestId
                                  ? {
                                        ...candidate,
                                        requestStatus: result.status,
                                        expirationReason: result.expirationReason,
                                        direction: result.direction,
                                        canRequest: false,
                                    }
                                  : candidate,
                          ),
                          archived: current.archived.map((request) =>
                              request.requestId === requestId ? result : request,
                          ),
                      },
            );
            setAttempt((value) => value + 1);
            if (result.status === "EXPIRED")
                return { expired: result.expirationReason ?? "UNKNOWN" };
            return result.status === status;
        },
        uncertain: mutation.uncertain,
        async send(candidateSearchId: number) {
            if (confirmed || state.phase !== "loaded" || state.historyUnavailable) return false;
            const candidate = state.candidates.find((item) => item.searchId === candidateSearchId);
            if (!candidate || candidate.overlapEndDate < koreanDate()) {
                setAttempt((n) => n + 1);
                return { expired: "PERIOD_EXPIRED" as const };
            }
            const result = await mutation.run(candidateSearchId, (signal) =>
                api.call("sendCompanionRequest", {
                    params: { path: { searchId } },
                    body: { candidateSearchId },
                    signal,
                }),
            );
            if (!result) return false;
            generation.current++;
            setState((current) =>
                current.phase !== "loaded"
                    ? current
                    : {
                          ...current,
                          candidates: current.candidates.map((candidate) =>
                              candidate.searchId === result.candidateSearchId
                                  ? {
                                        ...candidate,
                                        canRequest: false,
                                        direction: result.direction,
                                        requestId: result.requestId,
                                        requestStatus: result.status,
                                        expirationReason: result.expirationReason,
                                    }
                                  : candidate,
                          ),
                      },
            );
            setAttempt((n) => n + 1);
            if (result.status === "EXPIRED")
                return { expired: result.expirationReason ?? "UNKNOWN" };
            return result.status === "PENDING" && result.direction === "SENT";
        },
        retryHistory: () => {
            generation.current++;
            setAttempt((value) => value + 1);
        },
        retry: () => {
            mutation.clearUncertain();
            responseMutation.clearUncertain();
            generation.current++;
            setState({ phase: "searching" });
            setAttempt((value) => value + 1);
        },
    };
}

function canCheckMatches(post: MatchingRegistration) {
    return (
        post.status === "ACTIVE" && post.destinationId !== null && post.matchingStatus !== "SKIPPED"
    );
}

export function useMatchedRecruitments(
    searches: MatchingRegistration[],
    view: "entry" | "mine" | null,
    reload: () => void,
) {
    const refreshPosts = useEffectEvent(reload);
    const [accepted, setAccepted] = useState<ReadonlyMap<number, CompanionRequest>>(new Map());
    const [checkedPosts, setCheckedPosts] = useState<MatchingRegistration[]>();
    type MatchSummary = MatchCounts & { revision: number | undefined };
    const [matches, setMatches] = useState<ReadonlyMap<number, MatchSummary>>(new Map());
    const [historyIds, setHistoryIds] = useState<ReadonlySet<number>>(new Set());
    const [failed, setFailed] = useState(false);
    useEffect(() => {
        if (!view) return;
        const active = searches.filter(canCheckMatches);
        const posts =
            view === "mine"
                ? searches
                : searches.filter((post) => canCheckMatches(post) || post.status === "CONFIRMED");
        // 첫 화면에서는 확정된 동행을 한 번만 읽고, 모집 중인 글만 주기적으로 갱신한다.
        const confirmedHistory = new Map<number, CompanionRequest[]>();
        return pollWhileVisible(
            async (signal) => {
                const today = koreanDate();
                const [answers, requestAnswers] = await Promise.all([
                    Promise.allSettled(
                        active.map((post) =>
                            readCandidates(post.id, candidateSort(post), today, signal),
                        ),
                    ),
                    Promise.allSettled(
                        posts.map(async (post) => {
                            const cached = confirmedHistory.get(post.id);
                            if (cached) return cached;
                            const confirmed = view === "entry" && post.status === "CONFIRMED";
                            const history = await api.call("listCompanionRequests", {
                                params: {
                                    path: { searchId: post.id },
                                    ...(confirmed && { query: { status: "ACCEPTED" as const } }),
                                },
                                signal,
                            });
                            if (confirmed && history.length) confirmedHistory.set(post.id, history);
                            return history;
                        }),
                    ),
                ]);
                if (signal.aborted) return null;
                setFailed(
                    answers.some((answer) => answer.status === "rejected") ||
                        requestAnswers.some(
                            (answer, index) =>
                                answer.status === "rejected" &&
                                (view === "mine" || posts[index]?.status !== "CONFIRMED"),
                        ),
                );
                const confirmations = new Map<number, CompanionRequest>();
                let changed = false;
                posts.forEach((post, index) => {
                    const result = requestAnswers[index];
                    if (result?.status !== "fulfilled") return;
                    const request = result.value.find(
                        (item) => item.status === "ACCEPTED" && item.searchId === post.id,
                    );
                    if (!request) {
                        if (
                            post.status === "CONFIRMED" &&
                            result.value.some(
                                (item) => item.searchId === post.id && item.status === "CANCELLED",
                            )
                        )
                            changed = true;
                        return;
                    }
                    if (post.status !== "CONFIRMED" && request.roomId !== null) changed = true;
                    if (post.status === "CONFIRMED") confirmations.set(post.id, request);
                });
                setCheckedPosts(searches);
                setAccepted(confirmations);
                if (changed) refreshPosts();
                setHistoryIds(
                    (previous) =>
                        new Set(
                            posts
                                .filter((post, index) => {
                                    if (post.status === "ACTIVE") return false;
                                    const result = requestAnswers[index];
                                    return result?.status === "fulfilled"
                                        ? result.value.length > 0
                                        : previous.has(post.id);
                                })
                                .map((post) => post.id),
                        ),
                );
                const summaries = new Map<number, MatchSummary>();
                const historyById = new Map(
                    posts.map((post, index) => [post.id, requestAnswers[index]]),
                );
                active.forEach((post, index) => {
                    const answer = answers[index];
                    const history = historyById.get(post.id);
                    if (answer?.status !== "fulfilled") return;
                    const archived = mergeRequests(
                        answer.value,
                        history?.status === "fulfilled" ? history.value : [],
                    );
                    const candidates = [...answer.value.values()];
                    summaries.set(post.id, {
                        revision: post.matchingRevision,
                        ...countMatches(candidates, archived),
                    });
                });
                setMatches((previous) => {
                    const next = new Map(summaries);
                    active.forEach((post, index) => {
                        const answer = answers[index];
                        const last = previous.get(post.id);
                        if (
                            answer?.status === "rejected" &&
                            last &&
                            last.revision === post.matchingRevision &&
                            !(
                                answer.reason instanceof ApiError &&
                                [404, 409].includes(answer.reason.status ?? 0)
                            )
                        ) {
                            next.set(post.id, last);
                        }
                    });
                    return next;
                });
                return posts.length > confirmedHistory.size ? 30000 : null;
            },
            () => {
                setFailed(true);
            },
        );
    }, [view, searches]);
    const matchCounts = new Map<number, MatchCounts>();
    let ready = !failed && checkedPosts === searches;
    for (const post of searches) {
        if (!canCheckMatches(post)) continue;
        const summary = matches.get(post.id);
        if (!summary || summary.revision !== post.matchingRevision) ready = false;
        else if (summary.count) matchCounts.set(post.id, summary);
    }
    return { accepted, matchCounts, historyIds, failed, ready };
}
