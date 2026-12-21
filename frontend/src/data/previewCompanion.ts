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
    messageId: number,
    senderId: number,
    content: string,
    createdAt: string,
): ChatMessage {
    return {
        roomId: confirmedSearchId,
        messageId,
        senderId,
        content,
        createdAt,
        clientMessageId: null,
    };
}

export const previewCompanionRoom = {
    roomId: confirmedSearchId,
    unread: 1,
    mate,
    messages: [
        message(1, 2, "안녕하세요! 24일에 광안리에서 만날까요?", "2026-12-12T07:01:00Z"),
        message(2, 1, "좋아요! 오후 4시에 광안역 3번 출구에서 어때요?", "2026-12-12T07:03:00Z"),
        message(3, 2, "네, 거기서 만나서 해변까지 같이 걸어요!", "2026-12-12T07:04:00Z"),
    ],
};
