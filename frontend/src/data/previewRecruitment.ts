import {
    applicationIssue,
    registeredFacts,
    profileFacts,
    type PreviewIdentity,
} from "./previewEligibility";
import { createPreviewInbox } from "./previewInbox";
import type {
    Application,
    Conversation,
    Detail,
    Draft,
    Filters,
    Post,
    Profile,
    Tab,
} from "@/hooks/recruitment.types";
import {
    addCalendarDays,
    calendarToday,
    formatCalendarDate,
} from "@/components/ui/inputs/calendar";

const exampleViewer: Profile = {
    userId: 1,
    nickname: "여행자",
    profileImageUrl: "/brand/avatars/coast.svg",
    ageDecade: null,
    gender: null,
};
const friend: Profile = {
    userId: 2,
    nickname: "노을",
    profileImageUrl: "/brand/avatars/dusk.svg",
    ageDecade: 20,
    gender: "FEMALE",
};
const exampleGuest: Profile = {
    userId: 3,
    nickname: "바다",
    profileImageUrl: "/brand/avatars/sea.svg",
    ageDecade: null,
    gender: null,
};
const places = [
    "제주",
    "부산",
    "강릉",
    "경주",
    "서울",
    "여수",
    "속초",
    "전주",
    "인천",
    "통영",
    "서귀포",
    "수원",
].map((name, id) => ({
    name,
    id: id + 1,
}));
const style = { planning: 2, "daily-pace": 2, "time-together": 4, spending: 3 };
const examples = [
    [
        "올레길과 작은 책방을 함께 걸어요",
        "오전에는 올레길을 걷고 오후에는 동네 책방과 카페를 둘러봐요. 편한 신발만 챙겨 오세요.",
    ],
    [
        "광안리에서 노을 사진 찍어요",
        "필름 카메라로 바다와 골목을 담고 싶어요. 저녁은 시장에서 같이 먹어요.",
    ],
    ["느긋한 바다 여행, 커피 한 잔 어때요?", "아침 산책과 커피를 좋아하는 분을 찾아요."],
    ["자전거로 둘러보는 천년 고도", "자전거를 빌려 고분과 박물관을 둘러봐요."],
    ["한강 피크닉과 전시 관람", "전시를 보고 해 질 무렵 한강에서 피크닉을 즐겨요."],
    ["밤바다와 섬을 찾아서", "첫날은 해안 산책, 둘째 날은 배를 타고 섬에 가요."],
    [
        "설악산 산책과 바다 앞 아침 식사",
        "천천히 산길을 걷고 속초 중앙시장에서 맛있는 아침을 함께 먹어요.",
    ],
    ["한옥마을 골목 따라 걷는 주말", "조용한 골목에서 사진을 찍고 근처 찻집에 들러요."],
    [
        "개항장과 차이나타운 맛집 탐방",
        "인천역에서 만나 오래된 건물들을 구경한 다음 점심을 같이 먹어요.",
    ],
    ["통영에서 보내는 느린 하루", "해저터널과 미륵산을 둘러보고 저녁에 항구에서 노을을 봐요."],
    [
        "서귀포에서 감귤 따러 가요",
        "귤밭 체험하고 근처 바닷가에서 점심 드실 분 계신가요? 차로 같이 이동해요.",
    ],
    ["화성 성곽 따라 야경 산책", "행궁동에서 저녁을 먹고 방화수류정까지 천천히 걸어요."],
    ["제주 동쪽에서 일출 보실 분", "성산에서 해 뜨는 걸 보고 근처에서 아침을 먹어요."],
    ["영도 흰여울길 필름 산책", "흰여울문화마을에서 사진 찍고 바다 보이는 카페에 갈 예정이에요."],
    ["강릉에서 당일치기 빵집 투어", "강릉역에서 만나 버스로 두세 곳만 가볍게 둘러봐요."],
    ["황리단길 골목 맛집 탐방", "여러 메뉴를 조금씩 나눠 먹으며 골목도 천천히 걸어요."],
    ["서울숲에서 한강까지", "서울숲에서 만나 강변까지 산책하고 성수에서 저녁 먹어요."],
    ["여수에서 즐기는 해상 케이블카", "자산공원에서 만나 돌산 쪽으로 건너가 야경까지 봐요."],
    ["속초 바닷길을 따라 달려요", "아침에 영랑호 둘레를 가볍게 뛰고 든든하게 밥 먹어요."],
    ["전주 남부시장 야시장 구경", "간식도 나눠 먹고 한옥마을 밤 산책도 함께해요."],
    ["송도에서 수상 택시 타요", "센트럴파크에서 산책하고 저녁에 같이 수상 택시 타실 분을 구해요."],
    ["통영 섬 트레킹 하루 코스", "배로 섬에 들어가 산책하고 오후에 나오는 일정이에요."],
    ["서귀포에서 폭포 보러 갈까요?", "천지연폭포를 보고 올레시장에서 간단하게 점심을 먹어요."],
    ["수원에서 만나는 주말 전시", "시립미술관에서 전시 보고 근처에서 커피도 마셔요."],
    ["제주 서쪽 해안 드라이브", "협재에서 출발해서 해안을 따라 노을을 보러 가요."],
    ["부산 항구와 골목에서 보내는 하루", "아침 시장부터 산복도로 전망대까지 함께 걸어요."],
    ["안목해변에서 여유로운 오후", "바닷가에서 책을 읽고 막국수 먹으러 가요."],
    ["경주 보문호 둘레길 걸어요", "호숫가를 산책하고 천천히 점심을 먹어요."],
] as const;
const hosts: Profile[] = [
    friend,
    exampleViewer,
    ...(
        [
            ["모래", "explorer", 20, "FEMALE"],
            ["산들", "dog", 30, "MALE"],
            ["해솔", "poet", 30, "FEMALE"],
            ["별하", "night", 20, "FEMALE"],
            ["여울", "sea", 30, "MALE"],
            ["소담", "cat", 20, "FEMALE"],
            ["하늘", "flight", 30, "MALE"],
            ["나루", "traveler", 30, "MALE"],
            ["초록", "rabbit", 20, "FEMALE"],
            ["단비", "sunrise", 30, "FEMALE"],
        ] as const
    ).map(([nickname, avatar, ageDecade, gender], index) => ({
        ageDecade,
        gender,
        userId: index + 4,
        nickname,
        profileImageUrl: "/brand/avatars/" + avatar + ".svg",
    })),
];

const conditions: Record<
    number,
    Partial<Pick<Post, "preferredGender" | "preferredMinAge" | "preferredMaxAge">>
> = {
    1: { preferredGender: "FEMALE", preferredMinAge: 25, preferredMaxAge: 30 },
    2: { preferredMinAge: 25, preferredMaxAge: 30 },
    4: { preferredMinAge: 35 },
    5: { preferredGender: "FEMALE" },
    6: { preferredGender: "FEMALE", preferredMinAge: 25, preferredMaxAge: 34 },
    7: { preferredMinAge: 30, preferredMaxAge: 39 },
    8: { preferredMaxAge: 30 },
};

type Entry = { detail: Detail; chat: Conversation; members: Profile[]; thumbnail?: string | null };
export function createRecruitmentPreview(example: string | null = null) {
    const today = formatCalendarDate(calendarToday());
    let identity: PreviewIdentity = {
        birthDate: `${Number(today.slice(0, 4)) - 27}-01-01`,
        gender: "FEMALE",
    };
    const me = { ...exampleViewer };
    const guestFacts = registeredFacts(identity, today);
    const guest = { ...exampleGuest, ...profileFacts(guestFacts) };
    const secondFacts = { age: 30, gender: "MALE" } as const;
    const secondGuest: Profile = {
        userId: 14,
        nickname: "봄이",
        profileImageUrl: "/brand/avatars/sunrise.svg",
        ...profileFacts(secondFacts),
    };
    function issue(post: Post, applicant: Profile = me) {
        const facts =
            applicant.userId === me.userId
                ? registeredFacts(identity, today)
                : applicant.userId === secondGuest.userId
                  ? secondFacts
                  : guestFacts;
        return applicationIssue(post, facts);
    }
    function chatAccess(post: Post): Detail["chatAccess"] {
        if (post.host.userId === me.userId) return "OWN_POST";
        if (post.status !== "OPEN") return "UNAVAILABLE";
        const reason = issue(post);
        if (reason === "missingGender" || reason === "wrongGender") return "GENDER_MISMATCH";
        return reason ? "AGE_MISMATCH" : "CAN_OPEN";
    }
    let nextId = 1;
    let nextApplicationId = 1;
    const inbox = createPreviewInbox(me);
    const opened = new Set<number>();
    const applications = new Map<number, Application>();
    const entries = new Map<number, Entry>();
    const rooms = new Map<number, Conversation>();
    const previousApplications: Application[] = [];
    const left = new Set<number>();
    function get(id: number) {
        const item = entries.get(id);
        if (!item) throw new Error("missing preview");
        return item;
    }
    function excerpt(description: string) {
        const characters = Array.from(description);
        return characters.length > 120 ? characters.slice(0, 120).join("") + "…" : description;
    }
    function add(body: Draft, host: Profile) {
        const id = nextId++;
        const viewerIsHost = host.userId === me.userId;
        const { description, ...fields } = body;
        const recruitment: Post = {
            ...fields,
            descriptionPreview: excerpt(description),
            host: viewerIsHost ? me : host,
            recruitmentId: id,
            destinationName: places.find((item) => item.id === body.destinationId)?.name ?? "",
            memberCount: 1,
            status: "OPEN",
            preferredGender: body.preferredGender ?? null,
            preferredMinAge: body.preferredMinAge ?? null,
            preferredMaxAge: body.preferredMaxAge ?? null,
            travelStyle: body.travelStyle ?? style,
        };
        const participation = viewerIsHost ? "HOST" : "NONE";
        const detail: Detail = {
            recruitment,
            participation,
            description,
            chatAccess: chatAccess(recruitment),
            roomId: null,
            tripId: null,
        };
        const chat: Conversation = {
            recruitment,
            viewerIsHost,
            roomId: 50000 + id,
            guest: viewerIsHost ? guest : me,
            participation: "NONE",
            application: null,
        };
        rooms.set(chat.roomId, chat);
        entries.set(id, { detail, chat, members: [] });
        return detail;
    }
    function sync(item: Entry) {
        const { chat, members, detail } = item;
        const post = detail.recruitment;
        post.memberCount = members.length + 1;
        post.status = detail.tripId
            ? "CONFIRMED"
            : post.memberCount >= post.capacity
              ? "CLOSED"
              : "OPEN";
        if (!chat.viewerIsHost) detail.participation = chat.participation;
        if (detail.roomId === null) detail.chatAccess = chatAccess(post);
    }
    function apply(chat: Conversation, messageId = 1, initial = false) {
        const id = chat.recruitment.recruitmentId;
        const item = get(id);
        if (
            chat.recruitment.status !== "OPEN" ||
            chat.participation !== "NONE" ||
            issue(chat.recruitment, chat.guest)
        )
            throw new Error("Unavailable preview application");
        if (chat.application) previousApplications.push(chat.application);
        chat.application = {
            applicationId: nextApplicationId++,
            messageId,
            outcomeMessageId: null,
            recruitmentId: id,
            roomId: chat.roomId,
            applicant: chat.guest,
            status: "PENDING",
        };
        const { application, recruitment } = chat;
        applications.set(application.applicationId, application);
        opened.add(chat.roomId);
        if (!initial || chat.viewerIsHost)
            inbox.send({
                type: "RECRUITMENT_APPLIED",
                recipient: recruitment.host,
                postId: id,
                context: recruitment.title,
                time: "justNow",
                target: { key: "application", id: application.applicationId },
            });
        chat.participation = "PENDING";
        sync(item);
        return application;
    }
    function decide(
        chat: Conversation,
        status: Application["status"],
        outcomeMessageId: number | null = null,
        time: "justNow" | "halfHour" | "fiveMinutes" = "justNow",
    ) {
        const id = chat.recruitment.recruitmentId;
        const item = get(id);
        if (chat.application?.status !== "PENDING") return;
        if (
            status === "ACCEPTED" &&
            (chat.recruitment.status !== "OPEN" || issue(chat.recruitment, chat.guest))
        )
            throw new Error("Unavailable preview acceptance");
        chat.application.status = status;
        chat.application.outcomeMessageId = outcomeMessageId;
        chat.participation = status === "ACCEPTED" ? "MEMBER" : "NONE";
        if (status === "ACCEPTED") item.members.push(chat.guest);
        if (status === "ACCEPTED" || status === "REJECTED")
            inbox.send({
                type: status === "ACCEPTED" ? "RECRUITMENT_ACCEPTED" : "RECRUITMENT_REJECTED",
                recipient: chat.guest,
                postId: id,
                context: chat.recruitment.title,
                time,
                target: { key: "application", id: chat.application.applicationId },
            });
        sync(item);
    }
    function closePending(id: number, reason: "CONDITIONS_CHANGED" | "CLOSED") {
        for (const room of rooms.values()) {
            if (room.recruitment.recruitmentId === id && room.application?.status === "PENDING")
                decide(room, reason);
        }
    }
    const date = (offset: number) => formatCalendarDate(addCalendarDays(calendarToday(), offset));
    examples.forEach(([title, description], index) => {
        add(
            {
                title,
                description,
                ...conditions[index + 1],
                destinationId: (index % places.length) + 1,
                startDate: date(5 + index * 4),
                endDate: date(8 + index * 4),
                capacity: (index % 3) + 3,
                travelStyle: { ...style, planning: (index % 5) + 1, spending: 5 - (index % 5) },
            },
            hosts[index] ?? hosts[2 + (index % (hosts.length - 2))] ?? friend,
        );
    });
    // 같은 모집글의 참여 멤버와 신청 대기자는 각자의 1:1 채팅방을 사용한다.
    const joinedRoom: Conversation = {
        ...get(2).chat,
        roomId: 50000,
        guest: friend,
        participation: "MEMBER",
    };
    rooms.set(joinedRoom.roomId, joinedRoom);
    get(2).members.push(friend);
    function notifyChat(room: Conversation, time: "justNow" | "oneHour" = "justNow") {
        inbox.send({
            type: "RECRUITMENT_CHAT_OPENED",
            recipient: room.recruitment.host,
            postId: room.recruitment.recruitmentId,
            context: room.recruitment.title,
            time,
            target: { key: "chat", id: room.roomId },
        });
    }
    notifyChat(joinedRoom, "oneHour");
    // 신청자가 채팅에서 수락과 거절 결과를 각각 확인하는 예시.
    for (const [id, status] of [
        [8, "REJECTED"],
        [3, "ACCEPTED"],
    ] as const) {
        get(id).detail.roomId = get(id).chat.roomId;
        get(id).detail.chatAccess = "EXISTING_ROOM";
        apply(get(id).chat, 1, true);
        decide(get(id).chat, status, 2, status === "ACCEPTED" ? "fiveMinutes" : "halfHour");
    }
    const firstRoom = get(2).chat;
    const secondRoom: Conversation = { ...firstRoom, roomId: 49999, guest: secondGuest };
    rooms.set(secondRoom.roomId, secondRoom);
    apply(firstRoom);
    apply(secondRoom);
    // 변경 전에는 조건에 맞았던 채팅과 신청 이력을 먼저 만든다.
    if (example === "existing") {
        const item = get(1);
        item.detail.roomId = item.chat.roomId;
        item.detail.chatAccess = "EXISTING_ROOM";
        opened.add(item.chat.roomId);
    }
    if (example === "changed") {
        get(2).detail.recruitment.preferredMinAge = 29;
        closePending(2, "CONDITIONS_CHANGED");
    }
    if (example === "reevaluate") {
        guestFacts.age = 35;
        Object.assign(guest, profileFacts(guestFacts));
    }
    function updateIdentity(value: PreviewIdentity) {
        identity = value;
        Object.assign(me, profileFacts(registeredFacts(identity, today)));
        for (const item of entries.values()) sync(item);
    }
    updateIdentity({
        birthDate:
            example === "missing-age" || example === "missing-both"
                ? ""
                : example === "existing" || example === "wrong-age"
                  ? `${Number(today.slice(0, 4)) - 35}-01-01`
                  : identity.birthDate,
        gender:
            example === "missing-gender" || example === "missing-both"
                ? null
                : example === "wrong-gender"
                  ? "MALE"
                  : identity.gender,
    });
    function chat(roomId: number) {
        const room = rooms.get(roomId);
        if (!room || left.has(roomId)) throw new Error("missing preview chat");
        const item = get(room.recruitment.recruitmentId);
        if (!room.viewerIsHost && item.detail.roomId !== roomId)
            throw new Error("missing preview chat");
        return room;
    }
    return {
        inbox,
        get identity() {
            return identity;
        },
        issue,
        updateIdentity,
        places,
        style,
        chat,
        apply,
        decide,
        detail: (id: number) => get(id).detail,
        thumbnail: (id: number) => entries.get(id)?.thumbnail,
        setThumbnail(id: number, image: string | null) {
            get(id).thumbnail = image;
        },
        list(tab: Tab, q: Filters) {
            const matches = Array.from(entries.values())
                .filter(({ detail }) => {
                    const p = detail.recruitment;
                    if (tab === "mine" && p.host !== me) return false;
                    if (tab === "joined" && detail.participation !== "MEMBER") return false;
                    return (
                        (!q.destinationId || q.destinationId === p.destinationId) &&
                        (!q.startDate || q.startDate <= p.endDate) &&
                        (!q.endDate || q.endDate >= p.startDate) &&
                        (!q.keyword || (p.title + detail.description).includes(q.keyword))
                    );
                })
                .map(({ detail }) => detail.recruitment)
                .sort(
                    (a, b) =>
                        Math.max(0, b.recruitmentId - examples.length) -
                        Math.max(0, a.recruitmentId - examples.length),
                );
            const size = q.size ?? 12,
                start = (q.page ?? 0) * size;
            return {
                recruitments: matches.slice(start, start + size),
                hasNext: matches.length > start + size,
            };
        },
        people(id: number) {
            const { members } = get(id);
            const memberRooms = new Map<number, number>();
            for (const room of rooms.values()) {
                if (
                    room.recruitment.recruitmentId === id &&
                    room.viewerIsHost &&
                    !left.has(room.roomId)
                )
                    memberRooms.set(room.guest.userId, room.roomId);
            }
            return members.map((member) => ({
                member,
                roomId: memberRooms.get(member.userId) ?? null,
            }));
        },
        previousApplications,
        received(id: number) {
            return Array.from(rooms.values()).flatMap(({ viewerIsHost, application }) =>
                viewerIsHost && application?.recruitmentId === id ? [application] : [],
            );
        },
        application(id: number) {
            const application = applications.get(id);
            if (!application) throw new Error("missing application");
            return application;
        },
        save(id: number | undefined, body: Draft) {
            if (!id) return add(body, me);
            const item = get(id);
            const post = item.detail.recruitment;
            if (
                post.preferredMinAge !== (body.preferredMinAge ?? null) ||
                post.preferredMaxAge !== (body.preferredMaxAge ?? null) ||
                post.preferredGender !== (body.preferredGender ?? null) ||
                post.destinationId !== body.destinationId ||
                post.startDate !== body.startDate ||
                post.endDate !== body.endDate
            )
                closePending(id, "CONDITIONS_CHANGED");
            const { description, ...fields } = body;
            Object.assign(post, fields, {
                destinationName: places.find((p) => p.id === body.destinationId)?.name,
            });
            item.detail.description = description;
            item.detail.recruitment.descriptionPreview = excerpt(description);
            sync(item);
            return item.detail;
        },
        deletePost(id: number) {
            entries.delete(id);
            inbox.removePost(id);
        },
        confirm(id: number) {
            const item = get(id);
            closePending(id, "CLOSED");
            item.detail.tripId = id;
            sync(item);
            return { tripId: id };
        },
        remove(id: number, userId = me.userId) {
            const item = get(id);
            item.members = item.members.filter((member) => member.userId !== userId);
            for (const room of rooms.values()) {
                if (room.recruitment.recruitmentId === id && room.guest.userId === userId)
                    room.participation = userId === me.userId ? "NONE" : "REMOVED";
            }
            sync(item);
        },
        open(id: number, intent: "chat" | "apply" = "chat") {
            const item = get(id);
            const { chatAccess } = item.detail;
            if (chatAccess !== "CAN_OPEN" && chatAccess !== "EXISTING_ROOM")
                throw new Error(chatAccess);
            // 게시글에서 바로 신청하면 방 생성 알림은 생략하고 신청 알림만 보낸다.
            if (intent === "apply" && issue(item.detail.recruitment))
                throw new Error("Conditions changed");
            if (!opened.has(item.chat.roomId) && intent === "chat") notifyChat(item.chat);
            opened.add(item.chat.roomId);
            item.detail.roomId = item.chat.roomId;
            item.detail.chatAccess = "EXISTING_ROOM";
            return item.chat;
        },
        leaveRoom(roomId: number) {
            const room = chat(roomId);
            if (room.viewerIsHost) {
                left.add(roomId);
                return;
            }
            const item = get(room.recruitment.recruitmentId);
            item.detail.roomId = null;
            item.detail.chatAccess = chatAccess(item.detail.recruitment);
        },
    };
}
