import { useContext } from "react";
import { Navigate, useLocation, useNavigate } from "react-router";
import {
    ACTIVE_RECRUITMENT_LIMIT,
    type MatchingConditions,
} from "@/hooks/api/matching/useCompanionMatching";
import type { MatchingRegistration } from "@/hooks/matching.types";
import { PreviewChatContext } from "@/hooks/usePreviewChat";
import { Avatar, Button } from "@/components/ui";
import { RecruitmentStatusBadge } from "@/components/features/matching/RecruitmentStatusBadge";
import { useTranslation } from "react-i18next";
import { MatchingPage, type RecruitmentPreview } from "@/pages/matching/MatchingPage";
import { cancelledCompanionRoom, confirmedSearchId } from "@/data/previewCompanion";
import { mockupUrl } from "@/routing/mockups";
import { RoamMatePreview } from "./RoamMatePreview";
import { roamMateCandidates } from "./roamMateCandidates";

const destinations = [
    { id: 1, name: "제주" },
    { id: 2, name: "부산" },
];
const defaultStyle = { planning: 2, "daily-pace": 2, "time-together": 4, spending: 3 };

function recruitment(
    id: number,
    conditions: MatchingConditions,
    status: MatchingRegistration["status"] = "ACTIVE",
): MatchingRegistration {
    return {
        id,
        updatedAt: new Date().toISOString(),
        destinationId: conditions.destinationId,
        startDate: conditions.startDate,
        endDate: conditions.endDate,
        title: conditions.title ?? null,
        introduction: conditions.introduction ?? null,
        status,
        legacyRegion: null,
        showAge: conditions.showAge ?? false,
        showGender: conditions.showGender ?? false,
        preferredGender: conditions.preferredGender ?? null,
        preferredMinAge: conditions.preferredMinAge ?? null,
        preferredMaxAge: conditions.preferredMaxAge ?? null,
        travelStyle: Object.fromEntries(
            Object.entries(defaultStyle).map(([code, fallback]) => [
                code,
                conditions.travelStyle?.[code as keyof typeof defaultStyle] ?? fallback,
            ]),
        ),
    };
}

const jejuPost = recruitment(1, {
    destinationId: 1,
    title: "제주, 바다 따라 천천히 걸어요",
    introduction: "함께 올레길을 걷고 작은 책방에도 들러요",
    startDate: "2026-12-18",
    endDate: "2026-12-21",
});
const busanPost = recruitment(2, {
    destinationId: 2,
    title: "부산 바닷가에서 함께 산책해요",
    introduction: "해 질 무렵 광안리를 같이 걸어요",
    startDate: "2026-12-18",
    endDate: "2026-12-21",
});

const closedPost = recruitment(
    6,
    {
        destinationId: 2,
        title: "해운대에서 아침 산책해요",
        introduction: "동백섬을 한 바퀴 걷고 아침을 먹어요.",
        startDate: "2026-12-26",
        endDate: "2026-12-27",
    },
    "CLOSED",
);

const cancelledPost = recruitment(
    cancelledCompanionRoom.searchId,
    {
        destinationId: 2,
        title: "영도 골목에서 사진 산책해요",
        introduction: "흰여울문화마을을 걷고 바다가 보이는 카페에 들러요",
        startDate: "2026-12-28",
        endDate: "2026-12-29",
    },
    "CLOSED",
);

const confirmedPost = recruitment(
    confirmedSearchId,
    {
        destinationId: 2,
        title: "광안리 해변에서 함께 걷고 사진 찍어요",
        introduction: "부산에서 크리스마스 이브를 보낼 롬 메이트를 찾아요.",
        startDate: "2026-12-23",
        endDate: "2026-12-25",
    },
    "CONFIRMED",
);

const expiredPost = {
    ...recruitment(
        5,
        {
            destinationId: 1,
            title: "제주 동백꽃길을 함께 걸어요",
            introduction: "동백꽃을 보고 위미항 근처에서 따뜻한 차를 마셔요.",
            startDate: "2026-12-05",
            endDate: "2026-12-07",
        },
        "EXPIRED",
    ),
    updatedAt: "2026-12-01T03:00:00Z",
};

const previewPosts = [jejuPost, confirmedPost, busanPost, cancelledPost, closedPost, expiredPost];

function candidatesFor(post: MatchingRegistration) {
    if (post.destinationId !== jejuPost.destinationId || post.status !== "ACTIVE") return [];
    return roamMateCandidates.flatMap((candidate) => {
        const start = post.startDate > candidate.startDate ? post.startDate : candidate.startDate;
        const end = post.endDate < candidate.endDate ? post.endDate : candidate.endDate;
        if (start > end) return [];
        return [
            {
                ...candidate,
                overlapStartDate: start,
                overlapEndDate: end,
                overlapDays: (Date.parse(end) - Date.parse(start)) / 86400000 + 1,
            },
        ];
    });
}

type Screen =
    "matching" | "matching-searching" | "matching-found" | "matching-empty" | "matching-delayed";

export function MatchingPreview({ screen }: { screen: Screen }) {
    const { t } = useTranslation();
    const chat = useContext(PreviewChatContext);
    const navigate = useNavigate();
    const location = useLocation();
    const searches = chat?.searches ?? previewPosts;
    const limitReached =
        searches.filter((post) => post.status === "ACTIVE").length >= ACTIVE_RECRUITMENT_LIMIT;
    function status(id: number, next: MatchingRegistration["status"]) {
        if (next === "ACTIVE" && limitReached) return Promise.resolve(false);
        chat?.setSearches(
            searches.map((post) =>
                post.id === id && post.status !== next
                    ? { ...post, status: next, updatedAt: new Date().toISOString() }
                    : post,
            ),
        );
        return Promise.resolve(true);
    }
    function open(screen: Screen, searchId: number, replace = false) {
        void navigate(mockupUrl(screen), {
            replace,
            state: {
                fromMatchingMain: true,
                searchId,
                hasMineParent: location.state?.matchingView === "mine" || !!location.state?.editId,
            },
        });
    }
    const activeRooms = new Map(
        chat?.rooms.flatMap((room) =>
            room.mate && !room.closed ? [[room.searchId, room] as const] : [],
        ),
    );
    if (screen === "matching") {
        const matchedIds = new Set(
            searches.filter((post) => candidatesFor(post).length > 0).map((post) => post.id),
        );
        const preview: RecruitmentPreview = {
            data: {
                searches,
                destinations,
                limitReached,
                canCreate: !limitReached,
                catalogLoading: false,
                catalogFailed: false,
                busy: false,
                failed: false,
                travelStyle: Object.entries(defaultStyle).map(([code, score]) => ({ code, score })),
                errorKey: "matchingFlow.saveError",
                getFailureReason: () =>
                    limitReached ? "matchingFlow.activeLimit" : "matchingFlow.saveError",
                reload: () => {},
                save: (body, id) => {
                    if (id === undefined && limitReached) return Promise.resolve(undefined);
                    const previous = searches.find((item) => item.id === id);
                    const post = recruitment(
                        id ?? Math.max(0, ...searches.map((value) => value.id)) + 1,
                        body,
                        previous && previous.status !== "ACTIVE" ? "CLOSED" : "ACTIVE",
                    );
                    chat?.setSearches([post, ...searches.filter((value) => value.id !== post.id)]);
                    return Promise.resolve(post);
                },
                close: (id) => status(id, "CLOSED"),
                resume: (id) => status(id, "ACTIVE"),
            },
            getCancellation(searchId, requestId) {
                if (!chat) return;
                const previous = chat.rooms.find(
                    (room) =>
                        room.closed &&
                        room.mate &&
                        room.searchId === searchId &&
                        (requestId === undefined || room.mate.requestId === requestId),
                );
                if (!previous?.mate) return;
                return {
                    nickname: previous.mate.nickname,
                    byMate: previous.roomId === cancelledCompanionRoom.roomId,
                    openHistory: () => chat.open(previous.roomId),
                };
            },
            openChat: (id) => {
                const room = activeRooms.get(id);
                if (room) chat?.open(room.roomId);
            },
            cancelMatch: (id) => {
                chat?.cancelMatch(id);
                return status(id, "CLOSED");
            },
            matchedIds,
            confirmedMates: new Map([...activeRooms].map(([id, room]) => [id, room.mate])),
            openResults: (id) => open("matching-found", id),
            startDiscovery: (id, origin) => open("matching-searching", id, origin !== "resume"),
        };
        return <MatchingPage preview={preview} />;
    }
    const sample =
        screen === "matching-empty" || screen === "matching-delayed" ? busanPost : jejuPost;
    const params = new URLSearchParams(location.search);
    const searchId = Number(params.get("searchId")) || location.state?.searchId || sample.id;
    const post = searches.find((post) => post.id === searchId) ?? sample;
    const candidates = candidatesFor(post).map((candidate) => {
        const cancelled = chat?.rooms.some(
            (room) =>
                room.closed &&
                room.mate &&
                room.searchId === post.id &&
                room.mate.searchId === candidate.searchId,
        );
        return cancelled
            ? { ...candidate, requestStatus: "CANCELLED" as const, canRequest: false }
            : candidate;
    });
    async function goToList(edit: boolean) {
        await navigate(mockupUrl("matching"), { replace: true, state: { matchingView: "mine" } });
        if (edit)
            await navigate(mockupUrl("matching"), {
                state: { matchingView: "find", editId: post.id },
            });
    }
    // 이전 수락 알림도 같은 요청의 현재 상태를 보여 준다.
    const requestId = Number(params.get("requestId"));
    const cancelled = chat?.rooms.find(
        (item) =>
            item.closed &&
            item.mate &&
            item.searchId === post.id &&
            item.mate.requestId === requestId,
    );
    if (cancelled) {
        return (
            <Navigate
                to={mockupUrl("matching")}
                state={{
                    matchingView: "mine",
                    previousResult: location.state?.previousResult,
                    cancelledRequestId: requestId,
                    searchId: post.id,
                }}
                replace
            />
        );
    }
    const room = activeRooms.get(post.id);
    if (chat && room?.mate) {
        return (
            <main id="main-content" className="join-room" tabIndex={-1}>
                <div className="join-room__card">
                    <RecruitmentStatusBadge status="CONFIRMED" />
                    <Avatar size="large" src={room.mate.profileImageUrl} />
                    <h1>{t("mockup.roomReady", { name: room.mate.nickname })}</h1>
                    <p>{post.title}</p>
                    <Button variant="brand" onClick={() => chat.open(room.roomId)}>
                        {t("mockup.openChat")}
                    </Button>
                    <Button variant="plain" onClick={() => void goToList(false)}>
                        {t("matchingEntry.mineTitle")}
                    </Button>
                </div>
            </main>
        );
    }
    return (
        <RoamMatePreview
            onAccept={(candidate) => {
                if (!chat || post.status !== "ACTIVE") return false;
                void status(post.id, "CONFIRMED");
                chat.create(post.id, candidate);
                return true;
            }}
            key={location.key}
            screen={screen}
            requestId={requestId}
            searchId={post.id}
            candidates={candidates}
            recruitmentTitle={post.title}
            onCloseRecruitment={() => {
                void status(post.id, "CLOSED").then(() => goToList(false));
            }}
            onEdit={() => void goToList(true)}
            onKeepRecruiting={() => void goToList(false)}
        />
    );
}
