# 모집 채팅 (`recruitment`)

`app.recruitment.enabled=true`일 때 모집글과 1:1 대화 API를 등록합니다. 이 문서는 모집글에서 시작하는 채팅을 다룹니다.

## 라우터

| 메서드 | 경로 | 인증·검증 | 역할 |
| --- | --- | --- | --- |
| `POST` | `/api/recruitments/{recruitmentId}/chat` | Bearer·문의자 | 대화방 개설 또는 기존 방 반환 |
| `GET` | `/api/recruitment-chats/{roomId}` | Bearer·방에 참여 중인 당사자 | 모집글 요약과 문의자의 참여·신청 상태 조회 |
| `DELETE` | `/api/recruitment-chats/{roomId}/guest` | Bearer·방에 참여 중인 방장 | 대화에서 문의자 내보내기 |

## 정책

- 새 문의와 자진 퇴장 후 재입장 시 모집 상태와 나이·성별 조건을 검사합니다. 조건 불일치와 자기 글 문의는 403, 정원 도달·여행 확정·기간 만료는 409입니다. 이미 참여 중인 대화는 모집이 끝나도 열 수 있습니다.
- 모집글을 잠근 뒤 문의자별로 방을 하나만 연결합니다. 최초 개설 시 방장과 문의자가 참여하며 방장에게 알림을 한 번 저장합니다.
- `viewerIsHost`는 조회자가 방장인지 나타냅니다. `participation`과 `application`은 모두 문의자 기준입니다. 신청 이력이 없으면 `application`은 null입니다. 미처리 신청은 여행 확정 시 `CLOSED`, 기간 만료 시 `EXPIRED`로 표시합니다. 조회 시 신청 원본은 변경하지 않습니다.
- 방을 나가려면 `DELETE /api/rooms/{roomId}/members/me`를 사용합니다. 문의자가 자진 퇴장하면 같은 방에 다시 참여할 수 있습니다. 대화에서 내보낸 문의자는 재입장할 수 없습니다. 모집 멤버 자격은 두 경우 모두 유지합니다.

## 검증

`./backend/gradlew -p backend test --tests '*RecruitmentChatServiceTest'`로 개설·알림·접근 권한·재입장·내보내기·신청 상태 조회를 확인합니다.

## 관련 문서

- [도메인 목록](../README.md)
- [방 참여와 퇴장](../room/README.md)
- [메시지](../chat/README.md)
- [알림](../notification/README.md)
