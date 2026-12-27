import { similarStyle, styleToDiscuss, multipleDifferences } from "./previewTravelStyles";
import {
    addCalendarDays,
    calendarToday,
    formatCalendarDate,
} from "@/components/ui/inputs/calendar";
import type { Candidate } from "@/hooks/matching.types";
import type { ChatMessage } from "@/hooks/chat.types";

export const confirmedSearchId = 4;
const mate = {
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
    travelStyleMatch: similarStyle,
    requestStatus: "ACCEPTED",
    direction: "SENT",
    requestId: 704,
    updatedAt: "2026-12-12T07:00:00Z",
} satisfies Candidate;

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

// 현재 모집 중인 게시글과 별개로 이미 확정된 1:1 대화 예시다.
const otherMates = [
    [
        "다온",
        "rabbit",
        "바닷가 산책로 입구에서 만나요!",
        "2026-12-14T01:10:00Z",
        "부산",
        "해운대에서 아침 산책해요",
        "이른 아침 해변을 걷고 근처에서 브런치를 먹어요.",
    ],
    [
        "산들",
        "explorer",
        "광안역에서 같이 출발할까요?",
        "2026-12-13T08:15:00Z",
        "부산",
        "광안리 야경을 함께 담아요",
        "광안역부터 해변까지 천천히 걸으며 사진을 찍어요.",
    ],
    [
        "이슬",
        "cat",
        "근처에 가보고 싶던 카페가 있어요.",
        "2026-12-15T03:40:00Z",
        "강릉",
        "안목 커피 거리에서 만나요",
        "바다가 보이는 카페에서 여유로운 오후를 보내요.",
    ],
    [
        "새봄",
        "sunrise",
        "필름 카메라도 챙겨 갈게요!",
        "2026-12-16T06:30:00Z",
        "경주",
        "필름 카메라로 담는 경주",
        "황리단길에서 대릉원까지 사진을 찍으며 걸어요.",
    ],
    [
        "한결",
        "sea",
        "해 질 무렵에 다리 조명이 켜진대요.",
        "2026-12-11T10:20:00Z",
        "부산",
        "광안대교의 저녁 풍경",
        "해가 질 무렵 다리에 불이 켜지는 순간을 보고 싶어요.",
    ],
    [
        "가람",
        "coast",
        "등대 앞 벤치에서 기다릴게요.",
        "2026-12-14T03:10:00Z",
        "제주",
        "김녕 등대까지 바닷길 산책",
        "바다를 따라 걷다가 등대 앞에서 잠시 쉬어 가요.",
    ],
    [
        "나루",
        "dog",
        "산책하고 따뜻한 차 한잔해요.",
        "2026-12-15T07:20:00Z",
        "서울",
        "북촌 골목과 한옥 찻집",
        "조용한 골목을 따라 걷고 따뜻한 차를 마셔요.",
    ],
    [
        "라온",
        "flight",
        "공항에 도착하면 연락드릴게요.",
        "2026-12-13T00:40:00Z",
        "제주",
        "공항에서 시작하는 제주 여행",
        "공항에서 만나 서쪽 해안도로를 함께 달려요.",
    ],
    [
        "미루",
        "poet",
        "바다가 보이는 책방을 찾았어요.",
        "2026-12-16T08:30:00Z",
        "강릉",
        "바다가 보이는 작은 책방",
        "서로 읽은 책을 소개하고 해변을 걸어요.",
    ],
    [
        "별빛",
        "night",
        "저녁에는 구름이 걷힌대요.",
        "2026-12-12T10:00:00Z",
        "평창",
        "별이 쏟아지는 밤하늘",
        "가벼운 산책 후 별을 보며 사진을 남겨요.",
    ],
    [
        "소담",
        "sand",
        "해변을 따라 천천히 걸어요.",
        "2026-12-14T06:25:00Z",
        "속초",
        "속초 해변에서 파도 소리 듣기",
        "해변을 따라 천천히 걸으며 바다를 즐겨요.",
    ],
    [
        "아람",
        "sunset",
        "저녁 먹을 곳은 제가 찾아볼게요.",
        "2026-12-15T09:10:00Z",
        "전주",
        "한옥마을 저녁 맛집 탐방",
        "한옥마을을 둘러보고 현지 음식을 나눠 먹어요.",
    ],
    [
        "유월",
        "traveler",
        "숙소에 짐 두고 출발할게요.",
        "2026-12-17T01:45:00Z",
        "여수",
        "여수 밤바다와 낭만포차",
        "해 질 무렵 만나 바다를 따라 걸어요.",
    ],
    [
        "초록",
        "alien",
        "근처에 작은 공원도 있어요.",
        "2026-12-16T04:20:00Z",
        "순천",
        "정원에서 보내는 하루",
        "산책로를 따라 걷고 그늘에서 피크닉을 해요.",
    ],
    [
        "하늬",
        "twilight",
        "내일도 좋은 날씨면 좋겠어요.",
        "2026-12-17T11:35:00Z",
        "제주",
        "애월에서 만나는 노을",
        "조용한 해변에서 일몰을 함께 기다려요.",
    ],
] as const;

const today = calendarToday();
const tripDate = (days: number) => formatCalendarDate(addCalendarDays(today, days));
export const otherCompanionRooms = otherMates.map(
    ([nickname, avatar, text, date, destination, title, introduction], index) => {
        const start = 1 + index;
        const overlapDays = 1 + (index % 3);
        const roomId = 100 + index;
        return {
            roomId,
            searchId: -roomId,
            destination,
            unread: 0,
            mate: {
                ...mate,
                searchId: 300 + index,
                requestId: 800 + index,
                nickname,
                title,
                introduction,
                age: index % 4 === 0 ? null : 22 + index,
                startDate: tripDate(start),
                endDate: tripDate(start + overlapDays + 1),
                overlapStartDate: tripDate(start + 1),
                overlapEndDate: tripDate(start + overlapDays),
                overlapDays,
                travelStyleMatch:
                    index % 4 === 1
                        ? styleToDiscuss
                        : index % 4 === 3
                          ? multipleDifferences
                          : similarStyle,
                profileImageUrl: `/brand/avatars/${avatar}.svg`,
                updatedAt: date,
            },
            messages: [message(roomId, 1, 2, text, date)],
        };
    },
);
