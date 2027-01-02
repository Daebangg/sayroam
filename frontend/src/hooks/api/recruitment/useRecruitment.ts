import { useContext, useEffect, useEffectEvent, useRef, useState } from "react";
import { api } from "@/api/api";
import { ApiError } from "@/api/apiError";
import { PreviewChatContext } from "@/hooks/usePreviewChat";
import type {
    Conversation,
    Detail,
    Draft,
    Filters,
    Post,
    Profile,
    Tab,
} from "@/hooks/recruitment.types";
import type { createRecruitmentPreview } from "@/data/previewRecruitment";
type Preview = ReturnType<typeof createRecruitmentPreview>;
import type { ChatTarget } from "@/hooks/chatContext";
import { notifyRoomChange } from "../chat/useRoomList";
import { pollWhileVisible } from "../matching/pollWhileVisible";

const lists = {
    all: "listRecruitments",
    mine: "listMyRecruitments",
    joined: "listJoinedRecruitments",
} as const;
const changed = new EventTarget();

const problems = {
    RECRUITMENT_CHAT_AGE_MISMATCH: "conditionMismatch",
    RECRUITMENT_CHAT_GENDER_MISMATCH: "conditionMismatch",
    RECRUITMENT_PLAN_LOCKED: "locked",
    RECRUITMENT_MEMBER_UNAVAILABLE: "missingMember",
    RECRUITMENT_DESTINATION_UNAVAILABLE: "missingPlace",
    RECRUITMENT_FULL: "full",
    RECRUITMENT_MEMBER_REMOVED: "REMOVED",
} as const;
type Problem =
    | (typeof problems)[keyof typeof problems]
    | "missing"
    | "failed"
    | "conflict"
    | "denied"
    | "invalid"
    | "uncertain";
function problem(error: unknown, write = false): Problem {
    if (error instanceof ApiError) {
        const code = error.problem?.code;
        if (code && Object.hasOwn(problems, code)) return problems[code as keyof typeof problems];
        if (error.status === 404) return "missing";
        if (error.status === 409) return "conflict";
        if (error.status === 403 || error.status === 401) return "denied";
        if (error.status === 400) return "invalid";
    }
    return write ? "uncertain" : "failed";
}

type Query<T> = { data: T | undefined; error: Problem | undefined; retry: () => void };
function useRead<T>(
    key: string,
    load: (signal: AbortSignal) => Promise<T>,
    sample: (store: Preview) => NoInfer<T>,
    options: { refreshMs?: number; lastMessageId?: number | undefined; active?: boolean } = {},
): Query<T> {
    const { refreshMs, lastMessageId, active = true } = options;
    const preview = useContext(PreviewChatContext)?.recruitment;
    const read = useEffectEvent(async (signal: AbortSignal) =>
        preview ? structuredClone(sample(preview)) : load(signal),
    );
    const [result, setResult] = useState<{ key: string; data?: T; error?: Problem }>();
    const [revision, update] = useState(0);
    const retry = () => update((n) => n + 1);
    useEffect(() => {
        // 닫기 전환 중에도 같은 방의 메시지 카드는 유지하고 조회만 중단한다.
        if (!key || !active) return;
        const refresh = () => update((n) => n + 1);
        const fail = (error: unknown) => setResult({ key, error: problem(error) });
        const stop = pollWhileVisible(
            async (signal) => {
                try {
                    const data = await read(signal);
                    if (!signal.aborted) setResult({ key, data });
                    if (data === null) return null;
                } catch (error) {
                    if (!signal.aborted) fail(error);
                    if (error instanceof ApiError && [403, 404].includes(error.status ?? 0))
                        return null;
                }
                return preview ? null : (refreshMs ?? null);
            },
            () => fail(null),
        );
        changed.addEventListener("change", refresh);
        changed.addEventListener(key, refresh);
        return () => {
            stop();
            changed.removeEventListener("change", refresh);
            changed.removeEventListener(key, refresh);
        };
    }, [key, revision, refreshMs, preview, lastMessageId, active]);
    const current = result?.key === key ? result : undefined;
    return { data: current?.data, error: current?.error, retry };
}
type PostFeed = {
    key: string;
    page: number;
    posts: Post[];
    hasNext: boolean;
    error?: Problem | undefined;
};
export function usePosts(tab: Tab, filters: Filters, enabled: boolean, userId?: number) {
    const preview = useContext(PreviewChatContext)?.recruitment;
    const key = JSON.stringify([preview ? "preview" : userId, tab, filters]);
    const [feed, setFeed] = useState<PostFeed>();
    const [request, setRequest] = useState({ key, page: 0 });
    if (request.key !== key) setRequest({ key, page: 0 });
    const page = request.page;
    const current = feed?.key === key ? feed : undefined;
    const loading = !current || current.page !== page;
    const read = useEffectEvent(async (signal: AbortSignal) => {
        const query = { ...filters, page };
        if (!preview) return api.call(lists[tab], { params: { query }, signal });
        if (page > 0)
            await new Promise<void>((resolve) => {
                const timer = window.setTimeout(resolve, 420);
                signal.addEventListener(
                    "abort",
                    () => {
                        window.clearTimeout(timer);
                        resolve();
                    },
                    { once: true },
                );
            });
        return structuredClone(preview.list(tab, query));
    });
    useEffect(() => {
        const reset = () => setRequest({ key, page: 0 });
        changed.addEventListener("change", reset);
        return () => changed.removeEventListener("change", reset);
    }, [key]);
    useEffect(() => {
        if (!enabled) return;
        const controller = new AbortController();
        const { signal } = controller;
        read(signal)
            .then((data) => {
                if (signal.aborted) return;
                setFeed((previous) => {
                    const entries = page > 0 && previous?.key === key ? previous.posts : [];
                    const byId = new Map(entries.map((post) => [post.recruitmentId, post]));
                    for (const post of data.recruitments) byId.set(post.recruitmentId, post);
                    return {
                        key,
                        page,
                        posts: Array.from(byId.values()),
                        hasNext: data.hasNext && data.recruitments.length > 0,
                    };
                });
            })
            .catch((error) => {
                if (!signal.aborted)
                    setFeed((previous) => ({
                        key,
                        page,
                        posts: page > 0 && previous?.key === key ? previous.posts : [],
                        hasNext: false,
                        error: problem(error),
                    }));
            });
        return () => controller.abort();
    }, [key, page, request, enabled]);
    return {
        posts: current?.posts ?? [],
        loading,
        hasNext: current?.hasNext ?? false,
        error: current?.error,
        loadMore: () => {
            if (current?.hasNext && !loading) setRequest({ key, page: page + 1 });
        },
        retry: () => {
            setFeed((previous) => previous && { ...previous, page: -1, error: undefined });
            setRequest({ key, page });
        },
    };
}
export function useCatalog() {
    return useRead(
        "catalog",
        async (signal) => (await api.call("listDestinations", { signal })).destinations,
        (store) => store.places,
    );
}
export function useStyle(enabled = true) {
    return useRead(
        enabled ? "style" : "",
        async (signal) => {
            const result = await api.call("getMyTravelStyle", { signal });
            return Object.fromEntries(
                result.items.flatMap((item) =>
                    item.score === null ? [] : [[item.code, item.score] as const],
                ),
            );
        },
        (store) => store.style,
    );
}
function postPath(recruitmentId: number) {
    return { path: { recruitmentId } };
}
export function usePost(id: number) {
    return useRead(
        "post" + id,
        (signal) => api.call("getRecruitment", { params: postPath(id), signal }),
        (store) => store.detail(id),
        { refreshMs: 30000 },
    );
}
export function usePeople(id: number, role: Detail["participation"], hostId: number) {
    const host = role === "HOST";
    return useRead(
        host ? "members" + id : role === "MEMBER" ? "profiles" + id : "",
        async (signal) => {
            if (!host) {
                const profiles = await api.call("listRecruitmentMemberProfiles", {
                    params: postPath(id),
                    signal,
                });
                return profiles
                    .filter((profile) => profile.userId !== hostId)
                    .map((member) => ({ member, roomId: null }));
            }
            const { members } = await api.call("listRecruitmentMembers", {
                params: postPath(id),
                signal,
            });
            return members;
        },
        (store) => store.people(id),
        { refreshMs: 15000 },
    );
}
export function useReceivedApplications(id: number) {
    return useRead(
        "received" + id,
        (signal) =>
            api.call("listReceivedRecruitmentApplications", { params: postPath(id), signal }),
        (store) => store.received(id),
        { refreshMs: 8000 },
    );
}
export function useApplication(id: number) {
    return useRead(
        "application" + id,
        (signal) =>
            api.call("getRecruitmentApplication", {
                params: { path: { applicationId: id } },
                signal,
            }),
        (store) => store.application(id),
    );
}
export function usePreviousApplications(
    chat: Conversation | null | undefined,
    hasEarlierMessages: boolean,
    active: boolean,
) {
    const postId = chat?.recruitment.recruitmentId;
    const latest = chat?.application;
    return useRead(
        latest?.messageId && hasEarlierMessages
            ? `history-${chat?.roomId}-${latest.messageId}`
            : "",
        async (signal) => {
            const applications =
                chat?.viewerIsHost && postId
                    ? await api.call("listReceivedRecruitmentApplications", {
                          params: postPath(postId),
                          signal,
                      })
                    : await api.call("listMyRecruitmentApplications", { signal });
            return applications.filter(
                (item) => item.roomId === chat?.roomId && item.messageId !== latest?.messageId,
            );
        },
        (store) => store.previousApplications.filter((item) => item.roomId === chat?.roomId),
        { active },
    );
}

export function useConversation(id: number, active: boolean, lastMessageId?: number) {
    const query = useRead(
        id ? "chat" + id : "",
        async (signal) => {
            try {
                return await api.call("getRecruitmentChat", {
                    params: { path: { roomId: id } },
                    signal,
                });
            } catch (error) {
                // 기존 동행 방도 COMPANION으로 내려온다. 모집 연결이 없는 방은 일반 채팅을 유지한다.
                if (error instanceof ApiError && error.status === 404) return null;
                throw error;
            }
        },
        (store) => store.chat(id),
        { refreshMs: 8000, lastMessageId, active },
    );

    // 상대방이 채팅에서 처리한 신청도 열려 있는 모집글에 바로 반영한다.
    const previous = useRef<Conversation | null>(null);
    useEffect(() => {
        const chat = query.data;
        const before = previous.current;
        previous.current = chat ?? null;
        if (!chat || before?.roomId !== chat.roomId) return;
        const id = chat.recruitment.recruitmentId;
        if (before.participation !== chat.participation) {
            changed.dispatchEvent(new Event("post" + id));
            if (chat.viewerIsHost) changed.dispatchEvent(new Event("members" + id));
        }
        if (
            chat.viewerIsHost &&
            (before.application?.applicationId !== chat.application?.applicationId ||
                before.application?.status !== chat.application?.status)
        ) {
            changed.dispatchEvent(new Event("received" + id));
        }
    }, [query.data]);
    return query;
}
export function chatTarget(chat: Conversation): ChatTarget {
    const peer = chat.viewerIsHost ? chat.guest : chat.recruitment.host;
    return recruitmentRoom(chat.roomId, peer);
}

export function recruitmentRoom(roomId: number, peer: Profile): ChatTarget {
    return {
        roomId,
        roomStatus: "ACTIVE",
        roomType: "COMPANION",
        tripTitle: null,
        companionNickname: peer.nickname,
        companionProfileImageUrl: peer.profileImageUrl,
    };
}

export function useRecruitmentActions() {
    const previewChat = useContext(PreviewChatContext);
    const preview = previewChat?.recruitment;
    const active = useRef<AbortController | null>(null);
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState<Problem>();
    useEffect(() => () => active.current?.abort(), []);
    function previewDecision(
        store: Preview,
        id: number,
        status: "WITHDRAWN" | "ACCEPTED" | "REJECTED",
    ) {
        const application = store.application(id);
        const room = previewChat?.rooms.find((item) => item.roomId === application.roomId);
        store.decide(
            store.chat(application.roomId),
            status,
            (room?.messages.at(-1)?.messageId ?? application.messageId ?? 0) + 1,
        );
        previewChat?.addApplicationMessage(application);
        return application;
    }

    async function run<T>(
        write: (signal: AbortSignal) => Promise<T>,
        sample: (store: Preview) => NoInfer<T>,
        done?: (result: T) => void,
    ) {
        if (active.current) return;
        const request = new AbortController();
        active.current = request;
        setBusy(true);
        setError(undefined);
        try {
            const result = preview ? sample(preview) : await write(request.signal);
            if (!request.signal.aborted) {
                done?.(result);
                changed.dispatchEvent(new Event("change"));
            }
        } catch (e) {
            if (!request.signal.aborted) {
                setError(problem(e, true));
                changed.dispatchEvent(new Event("change"));
            }
        } finally {
            if (!request.signal.aborted) setBusy(false);
            active.current = null;
        }
    }
    return {
        busy,
        error,
        dismissError: () => setError(undefined),
        save: (id: number | undefined, body: Draft, done: (post: Detail) => void) =>
            run(
                (signal) =>
                    id
                        ? api.call("updateRecruitment", { params: postPath(id), body, signal })
                        : api.call("createRecruitment", { body, signal }),
                (store) => store.save(id, body),
                done,
            ),
        deletePost: (id: number, done: () => void) =>
            run(
                (signal) => api.call("deleteRecruitment", { params: postPath(id), signal }),
                (store) => {
                    store.deletePost(id);
                    return undefined;
                },
                done,
            ),
        confirm: (id: number, done: (tripId: number) => void) =>
            run(
                (signal) => api.call("confirmRecruitment", { params: postPath(id), signal }),
                (store) => store.confirm(id),
                (r) => {
                    notifyRoomChange();
                    done(r.tripId);
                },
            ),
        leavePost: (id: number) =>
            run(
                (signal) => api.call("leaveRecruitment", { params: postPath(id), signal }),
                (store) => {
                    store.remove(id);
                    return undefined;
                },
            ),
        remove: (recruitmentId: number, memberUserId: number) =>
            run(
                (signal) =>
                    api.call("removeRecruitmentMember", {
                        params: { path: { recruitmentId, memberUserId } },
                        signal,
                    }),
                (store) => {
                    store.remove(recruitmentId, memberUserId);
                    return undefined;
                },
            ),
        open: (id: number, done: (target: ChatTarget) => void) =>
            run(
                (signal) => api.call("openRecruitmentChat", { params: postPath(id), signal }),
                (store) => store.open(id),
                (r) => {
                    notifyRoomChange();
                    done(chatTarget(r));
                },
            ),
        apply: (id: number, openRoom?: (roomId: number) => void) =>
            run(
                (signal) =>
                    api.call("applyForRecruitment", {
                        params: { ...postPath(id), query: { fromPost: !!openRoom } },
                        signal,
                    }),
                (store) => {
                    const chat = store.open(id, "apply");
                    const room = previewChat?.rooms.find((item) => item.roomId === chat.roomId);
                    const application = store.apply(
                        chat,
                        (room?.messages.at(-1)?.messageId ?? 0) + 1,
                    );
                    if (room) previewChat?.addApplicationMessage(application);
                    return application;
                },
                ({ roomId }) => {
                    notifyRoomChange();
                    openRoom?.(roomId);
                },
            ),
        withdraw: (applicationId: number) =>
            run(
                (signal) =>
                    api.call("withdrawRecruitmentApplication", {
                        params: { path: { applicationId } },
                        signal,
                    }),
                (store) => previewDecision(store, applicationId, "WITHDRAWN"),
            ),
        respond: (applicationId: number, status: "ACCEPTED" | "REJECTED") =>
            run(
                (signal) =>
                    api.call("respondToRecruitmentApplication", {
                        params: { path: { applicationId } },
                        body: { status },
                        signal,
                    }),
                (store) => previewDecision(store, applicationId, status),
            ),
        leaveRoom: (roomId: number, done: () => void) =>
            run(
                (signal) => api.call("leave", { params: { path: { roomId } }, signal }),
                (store) => {
                    store.leaveRoom(roomId);
                    return undefined;
                },
                () => {
                    notifyRoomChange();
                    done();
                },
            ),
    };
}
