import { useContext } from "react";
import { Navigate, useLocation, useNavigate } from "react-router";
import {
    ACTIVE_RECRUITMENT_LIMIT,
    type MatchingConditions,
} from "@/hooks/api/matching/useCompanionMatching";
import type { Candidate, MatchingRegistration } from "@/hooks/matching.types";
import { countMatches, type MatchCounts } from "@/hooks/recruitmentResults";
import { PreviewChatContext } from "@/hooks/usePreviewChat";
import { Avatar, Button } from "@/components/ui";
import { RecruitmentStatusBadge } from "@/components/features/matching/RecruitmentStatusBadge";
import { useTranslation } from "react-i18next";
import { MatchingPage, type RecruitmentPreview } from "@/pages/matching/MatchingPage";
import { previewMatching } from "@/data/preview";
import { cancelledCompanionRoom, confirmedSearchId } from "@/data/previewCompanion";
import { mockupUrl } from "@/routing/mockups";
import { RoamMatePreview } from "./RoamMatePreview";
import { matchingPreviewDate, roamMateCandidates } from "./roamMateCandidates";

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

const jejuPost = recruitment(previewMatching.searchId, {
    destinationId: 1,
    title: "제주, 바다 따라 천천히 걸어요",
    introduction: "함께 올레길을 걷고 작은 책방에도 들러요",
    startDate: matchingPreviewDate(2),
    endDate: matchingPreviewDate(5),
});
const busanPost = recruitment(2, {
    destinationId: 2,
    title: "부산 바닷가에서 함께 산책해요",
    introduction: "해 질 무렵 광안리를 같이 걸어요",
    startDate: matchingPreviewDate(2),
    endDate: matchingPreviewDate(5),
});
const seogwipoPost = recruitment(7, {
    destinationId: 1,
    title: "서귀포에서 겨울 바다를 담아요",
    introduction: "외돌개에서 황우지해안까지 가볍게 걸으며 서로 사진을 찍어 줘요.",
    startDate: matchingPreviewDate(10),
    endDate: matchingPreviewDate(12),
});

const closedPost = recruitment(
    6,
    {
        destinationId: 2,
        title: "해운대에서 아침 산책해요",
        introduction: "동백섬을 한 바퀴 걷고 아침을 먹어요.",
        startDate: matchingPreviewDate(10),
        endDate: matchingPreviewDate(11),
    },
    "CLOSED",
);

const cancelledPost = recruitment(
    cancelledCompanionRoom.searchId,
    {
        destinationId: 2,
        title: "영도 골목에서 사진 산책해요",
        introduction: "흰여울문화마을을 걷고 바다가 보이는 카페에 들러요",
        startDate: matchingPreviewDate(12),
        endDate: matchingPreviewDate(13),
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

function archivedPost(
    id: number,
    destinationId: number,
    startDay: number,
    title: string,
    introduction: string,
): MatchingRegistration {
    const endDay = startDay + (id % 3) + 1;
    return {
        ...recruitment(
            id,
            {
                destinationId,
                title,
                introduction,
                startDate: matchingPreviewDate(startDay),
                endDate: matchingPreviewDate(endDay),
            },
            endDay < 0 ? "EXPIRED" : "CLOSED",
        ),
        updatedAt: `${matchingPreviewDate(Math.min(-1, startDay - 7))}T03:00:00Z`,
    };
}

const previewPosts = [
    jejuPost,
    busanPost,
    seogwipoPost,
    confirmedPost,
    cancelledPost,
    closedPost,
    archivedPost(
        5,
        1,
        -11,
        "제주 동백꽃길을 함께 걸어요",
        "동백꽃을 보고 위미항 근처에서 따뜻한 차를 마셔요.",
    ),
    archivedPost(
        8,
        1,
        4,
        "구좌에서 당근 케이크 먹어요",
        "세화해변을 따라 걷다가 작은 베이커리에 들러요.",
    ),
    archivedPost(
        9,
        2,
        -14,
        "전포동 독립 서점 나들이",
        "각자 고른 책 한 권을 소개하고 커피 한 잔 해요.",
    ),
    archivedPost(10, 1, -18, "우도 자전거 한 바퀴", "천진항에서 만나 해안도로를 천천히 달려요."),
    archivedPost(
        11,
        2,
        6,
        "송정에서 첫 서핑에 도전해요",
        "오전 입문 강습을 함께 들을 분을 찾아요.",
    ),
    archivedPost(12, 1, -22, "비자림 숲길을 걸어요", "짧은 코스를 돌고 근처에서 국수를 먹어요."),
    archivedPost(
        13,
        2,
        -25,
        "초량 이바구길 사진 여행",
        "골목을 오르며 부산항 풍경을 필름에 담아요.",
    ),
    archivedPost(
        14,
        2,
        8,
        "다대포에서 노을을 기다려요",
        "해가 지기 전에 만나 모래사장에서 서로 사진을 찍어 줘요.",
    ),
    archivedPost(
        15,
        1,
        -29,
        "애월에서 바다 보며 책 읽어요",
        "한담해안산책로를 걷고 조용한 카페를 찾아요.",
    ),
    archivedPost(
        16,
        2,
        -33,
        "자갈치시장에서 아침 먹어요",
        "생선구이를 나눠 먹고 보수동 책방골목을 구경해요.",
    ),
    archivedPost(
        17,
        1,
        15,
        "성산일출봉에서 해돋이 봐요",
        "새벽에 매표소 앞에서 만나 함께 올라가요.",
    ),
    archivedPost(18, 2, -37, "기장 바닷길 드라이브", "대변항에서 출발해 죽성성당까지 가요."),
    archivedPost(19, 1, -41, "사려니숲길에서 쉬어 가요", "붉은오름 입구에서 만나 가볍게 산책해요."),
    archivedPost(
        20,
        2,
        18,
        "광안대교 야경을 그려요",
        "각자 스케치북을 챙겨 민락수변공원에서 만나요.",
    ),
    archivedPost(21, 1, -45, "한림에서 시장 구경해요", "오일장에서 간식을 사고 협재해변으로 가요."),
    archivedPost(
        22,
        2,
        -49,
        "태종대 등대까지 함께 걸어요",
        "전망대에서 잠시 쉬고 영도등대에 들러요.",
    ),
    archivedPost(
        23,
        1,
        21,
        "산방산 아래 유채꽃 사진 산책",
        "삼각대 없이도 서로 자연스러운 사진을 남겨 줘요.",
    ),
    archivedPost(24, 2, -53, "감천문화마을 골목 탐방", "마을 지도를 보며 작은 공방을 찾아다녀요."),
    archivedPost(25, 1, -57, "함덕에서 아침 조깅해요", "바다를 따라 3km 정도 편하게 뛰어요."),
    archivedPost(26, 2, 24, "해리단길 소품 가게 투어", "엽서와 문구를 좋아하는 분이면 좋겠어요."),
    archivedPost(
        27,
        1,
        -61,
        "오설록에서 차 한 잔 해요",
        "녹차밭을 둘러보고 좋아하는 차를 골라 봐요.",
    ),
    archivedPost(
        28,
        2,
        -65,
        "부산 영화의전당에서 영화 봐요",
        "저녁 상영이 끝나면 수영강을 따라 산책해요.",
    ),
];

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
    function accept(post: MatchingRegistration, candidate: Candidate) {
        if (!chat || post.status !== "ACTIVE") return false;
        void status(post.id, "CONFIRMED");
        chat.create(post.id, candidate);
        return true;
    }
    function currentCandidates(post: MatchingRegistration) {
        return candidatesFor(post).map((candidate) => {
            const cancelled = chat?.rooms.some(
                (room) =>
                    room.closed &&
                    room.mate &&
                    room.searchId === post.id &&
                    room.mate.searchId === candidate.searchId,
            );
            if (cancelled)
                return { ...candidate, requestStatus: "CANCELLED" as const, canRequest: false };
            if (chat?.rejectedRequests.has(`${post.id}:${candidate.requestId}`))
                return { ...candidate, requestStatus: "REJECTED" as const, canRequest: false };
            if (!candidate.requestStatus && chat?.sentPairs.has(`${post.id}:${candidate.searchId}`))
                return {
                    ...candidate,
                    requestStatus: "PENDING" as const,
                    direction: "SENT" as const,
                    canRequest: false,
                };
            return candidate;
        });
    }
    if (screen === "matching") {
        const matchCounts = new Map<number, MatchCounts>();
        for (const post of searches) {
            const candidates = currentCandidates(post);
            const counts = countMatches(candidates, []);
            if (counts.count) matchCounts.set(post.id, counts);
        }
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
                remove: async (id) => {
                    const post = searches.find((item) => item.id === id);
                    if (!chat || (post?.status !== "CLOSED" && post?.status !== "EXPIRED"))
                        return false;
                    chat.setSearches(searches.filter((item) => item.id !== id));
                    return true;
                },
                close: (id) => status(id, "CLOSED"),
                resume: (id) => status(id, "ACTIVE"),
            },
            openChat: (id) => {
                const room = activeRooms.get(id);
                if (room) chat?.open(room.roomId);
            },
            cancelMatch: (id) => {
                chat?.cancelMatch(id);
                return status(id, "CLOSED");
            },
            matchCounts,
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
    async function goToList(edit: boolean) {
        await navigate(mockupUrl("matching"), { replace: true, state: { matchingView: "mine" } });
        if (edit)
            await navigate(mockupUrl("matching"), {
                state: { matchingView: "find", editId: post.id },
            });
    }
    // 이전 수락 알림도 같은 요청의 현재 상태를 보여 준다.
    const requestId = Number(params.get("requestId")) || undefined;
    const cancelled = chat?.rooms.find(
        (item) =>
            requestId !== undefined &&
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
            onAccept={(candidate) => accept(post, candidate)}
            key={location.key}
            screen={screen}
            requestId={requestId}
            searchId={post.id}
            candidates={currentCandidates(post)}
            onReject={(id) => chat?.rejectRequest(post.id, id)}
            onSend={(id) => chat?.sendRequest(post.id, id)}
            recruitmentTitle={post.title}
            onCloseRecruitment={() => {
                void status(post.id, "CLOSED").then(() => goToList(false));
            }}
            onEdit={() => void goToList(true)}
            onKeepRecruiting={() => void goToList(false)}
        />
    );
}
