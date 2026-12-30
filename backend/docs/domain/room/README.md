# 방 (`room`)

채팅방의 유형과 회원 참여·나가기·읽은 위치를 관리합니다. 방 생성·참여의 업무 계기는 여행·동행·모집 서비스가 결정합니다.

## 라우터

| 메서드 | 경로 | 인증·검증 | 역할 |
| --- | --- | --- | --- |
| `GET` | `/api/rooms/{roomId}/members` | Bearer·JOINED | 방 멤버의 프로필·참여 상태 조회 |
| `DELETE` | `/api/rooms/{roomId}/members/me` | Bearer·JOINED | 본인이 방에서 나가기 |

방을 직접 생성하거나 임의 회원을 참여시키는 공개 API는 없습니다. 여행 생성·초대 참여, 동행 요청 수락, 모집 채팅 개설이 RoomService를 호출합니다.

## 정책

### 채팅방 상태

- 방 유형과 관계없이 새 방은 `ACTIVE`로 시작합니다. V31 적용 시 기존 방도 모두 `ACTIVE`로 유지합니다.
- `Room.close()`는 방을 `CLOSED`로 전환합니다. 여러 번 호출해도 방 유형, 참여자, 메시지와 읽은 위치는 그대로 유지됩니다.
- `GET /api/rooms`는 현재 참여 중인 방을 종료 여부와 관계없이 반환합니다. 각 방의 `roomStatus`는 `ACTIVE` 또는 `CLOSED`이며 종료 후에도 마지막 메시지와 미읽음 개수를 유지합니다.
- `Room.ensureWritable()`은 종료된 방에서 `ROOM_CLOSED` 오류를 발생시킵니다. 전송 가능 여부와 회원의 참여 여부는 별도로 확인합니다.
- 종료 권한과 시점은 호출하는 서비스가 확인합니다. `RoomService.close(roomId)`는 같은 트랜잭션에서 방을 잠그고 종료합니다. 없는 방은 `ROOM_NOT_FOUND`로 처리합니다. 방에는 동행 취소 등 종료 사유를 저장하지 않습니다.

### 유형과 참여

- RoomType은 TRIP·COMPANION이며 생성 후 변경하지 않습니다. 여행 생성은 TRIP, 동행 수락과 모집 채팅 개설은 COMPANION 방을 만듭니다.
- 방·회원 조합은 유일합니다. 처음 참여하면 멤버를 만들고, 이미 JOINED이면 재참여를 처리하지 않습니다.
- LEFT 회원이 다시 들어오면 같은 멤버 기록을 사용하고 joinedAt을 현재 UTC 시각으로 갱신하며 leftAt을 비웁니다.
- [모집 채팅](../recruitment/README.md)에서 방장이 문의자를 내보내면 KICKED로 바꿉니다. 나가기와 같은 이벤트를 보내고 재입장을 차단합니다.
- 참여 여부를 요구하는 기능은 JOINED만 허용합니다. 멤버 기록이 없거나 나간 상태면 403 `ROOM_ACCESS_DENIED`입니다.

### 나가기와 기록 보존

- 나가기는 상태를 LEFT로 바꾸고 나간 시각을 기록합니다. 멤버 행이나 방·여행·메시지를 삭제하지 않습니다. 이미 나간 회원의 재요청은 참여 상태 오류입니다.
- 멤버 목록에는 나간 회원도 포함하여 과거 메시지의 발신자를 찾을 수 있게 합니다.
- 일반 나가기가 커밋되면 본인의 모든 연결로 `ROOM_LEFT`를, 남은 회원에게 `MEMBER_CHANGED`를 `/user/queue/events`로 보냅니다. 클라이언트는 그 방 화면만 닫고 연결은 유지합니다. 나간 회원에게는 그 방의 이벤트를 더 보내지 않습니다.
- 회원 탈퇴 시 전체 방을 나가며, 개별 RoomMemberLeft 대신 계정 무효화 이벤트가 연결 종료를 담당합니다.

### 다른 도메인과의 경계

- 여행 접근 권한과 초대는 Trip, 동행 수락은 Companion, 모집글의 1:1 문의와 내보내기 권한은 Recruitment, 메시지와 미읽음 계산은 Chat이 담당합니다.
- RoomService는 참여 상태 확인·멤버 조회·읽은 위치 저장을 제공합니다. 타 도메인이 RoomMember를 직접 수정하지 않습니다.

## 검증

`RoomServiceTest`, `RoomControllerTest`, `RoomMemberTest`, `RoomMemberPushListenerTest`에서 참여·재참여·권한과 멤버 변화·나가기 이벤트를 확인합니다.

## 관련 문서

- [채팅](../chat/README.md)
- [실시간 연결·STOMP 계약](../../infrastructure/websocket.md)
- [여행](../trip/README.md)
- [동행 수락](../companion/requests.md)
- [RoomService](../../../src/main/java/com/daebangg/sayroam/room/application/service/RoomService.java)
- [도메인 목록](../README.md)
