import type { Candidate } from "@/hooks/matching.types";
import type { ChatMessage } from "@/hooks/chat.types";

export const confirmedSearchId = 4;
const mate: Candidate = {
    searchId: 204,
    nickname: "노을",
    profileImageUrl: "/brand/avatars/dusk.svg",
    title: "광안리에서 노을 사진 찍어요",
    introduction: "해변을 걷다가 해 질 무렵에 사진을 찍고 싶어요.",
    age: 26,
    gender: null,
    startDate: "2026-12-24",
    endDate: "2026-12-26",
    overlapStartDate: "2026-12-24",
    overlapEndDate: "2026-12-25",
    overlapDays: 2,
    travelStyleMatch: null,
    requestStatus: "ACCEPTED",
    direction: "SENT",
    requestId: 704,
    updatedAt: "2026-12-12T07:00:00Z",
};

function message(
    roomId: number,
    messageId: number,
    senderId: number,
    content: string,
    createdAt: string,
): ChatMessage {
    return {
        roomId,
        messageId,
        senderId,
        content,
        createdAt,
        clientMessageId: null,
    };
}

export const previewCompanionRoom = {
    roomId: confirmedSearchId,
    searchId: confirmedSearchId,
    unread: 1,
    mate,
    messages: [
        message(
            confirmedSearchId,
            1,
            2,
            "안녕하세요! 24일에 광안리에서 만날까요?",
            "2026-12-12T07:01:00Z",
        ),
        message(
            confirmedSearchId,
            2,
            1,
            "좋아요! 오후 4시에 광안역 3번 출구에서 어때요?",
            "2026-12-12T07:03:00Z",
        ),
        message(
            confirmedSearchId,
            3,
            2,
            "네, 거기서 만나서 해변까지 같이 걸어요!",
            "2026-12-12T07:04:00Z",
        ),
    ],
};

export const cancelledCompanionRoom = {
    roomId: 3,
    searchId: 3,
    unread: 0,
    closed: true,
    mate: {
        ...mate,
        searchId: 203,
        requestId: 703,
        nickname: "바다",
        profileImageUrl: "/brand/avatars/coast.svg",
        title: "영도에서 함께 사진 찍어요",
        introduction: "흰여울문화마을에서 산책하고 싶어요.",
        startDate: "2026-12-28",
        endDate: "2026-12-29",
        overlapStartDate: "2026-12-28",
        overlapEndDate: "2026-12-29",
        requestStatus: "CANCELLED" as const,
    },
    messages: [
        message(3, 1, 1, "28일에 영도에서 만날까요?", "2026-12-12T04:00:00Z"),
        message(
            3,
            2,
            2,
            "일정이 바뀌어서 이번에는 함께하기 어려울 것 같아요.",
            "2026-12-12T04:03:00Z",
        ),
        message(3, 3, 1, "알겠어요. 다음에 기회가 되면 함께해요!", "2026-12-12T04:05:00Z"),
    ],
};
