# 채팅 (`chat`)

방 참여 회원의 메시지 저장·실시간 전달·이력 조회와 읽은 위치·미읽음 개수를 제공합니다.

## 라우터

| 메서드 | 경로 | 인증·검증 | 역할 |
| --- | --- | --- | --- |
| `GET` | `/api/rooms/{roomId}/messages` | Bearer·JOINED | 마지막 수신 ID 이후 메시지 조회 |
| `POST` | `/api/rooms/{roomId}/messages` | Bearer·JOINED | `{clientMessageId, content}` 메시지 저장 |
| `PATCH` | `/api/rooms/{roomId}/read-position` | Bearer·JOINED | 마지막으로 읽은 메시지 ID 기록 |
| `GET` | `/api/rooms/{roomId}/messages/summary` | Bearer·JOINED | 미읽음 개수·마지막 메시지 ID 조회 |

### WebSocket·STOMP

| 종류 | 경로·목적지 | 인증·검증 | 역할 |
| --- | --- | --- | --- |
| WebSocket | `/ws` | STOMP CONNECT에서 인증 | 연결 진입점 |
| CONNECT | `Authorization: Bearer <accessToken>` | 토큰·활성 회원·인증 버전 | 연결 주체 확정 |
| SUBSCRIBE | `/user/queue/events` | 인증된 본인 연결 | 참여 중인 방의 메시지·멤버 변화와 본인의 방 나감 수신 |

웹소켓은 수신 전용입니다. 로그인한 동안 탭마다 연결 하나를 공유하고 연결 직후 개인 이벤트 큐 하나만 구독합니다. 방 화면을 여닫을 때 구독은 바꾸지 않고, 받은 이벤트를 방 ID로 나눠 처리합니다.

## 정책

### 메시지와 중복

- 발신자는 요청의 인증 주체이며 요청값으로 바꾸지 않습니다. 전송 전에 활성 계정·인증 버전·방 참여 여부를 확인합니다.
- TEXT 메시지는 빈 내용·공백만 있는 내용을 거절하고 최대 500 코드 포인트를 허용합니다. clientMessageId는 UUID 형식입니다.
- 새 메시지를 저장할 때는 방 종료와 같은 행 잠금을 잡고 상태를 확인합니다. 종료된 방에서는 `ROOM_CLOSED`(409)로 거부하고 전송 이벤트를 발행하지 않습니다. 참여 중인 회원은 종료 후에도 기존 메시지를 조회하고 읽은 위치를 갱신할 수 있습니다.
- 발신자·clientMessageId는 DB에서 유일합니다. 이미 저장된 같은 조합이면 재저장하지 않고 기존 메시지를 같은 201로 반환하며, 동시에 들어온 재전송이나 방 종료 후 기존 메시지의 재시도도 같습니다. 클라이언트는 메시지별 ID를 발급하고 재전송에는 같은 ID를 사용합니다.
- 메시지 저장 트랜잭션이 커밋된 후 그 시점에 참여 중인 회원의 이벤트 큐로 전달합니다. 이벤트 수신만으로 이력을 대신하지 않고 재연결 후 REST로 누락 구간을 조회합니다.

### 조회와 읽은 위치

- `afterId`는 기본 0, `size`는 기본 100·범위 1~100입니다. ID 오름차순이며 현재 joinedAt 이후의 메시지만 반환합니다.
- 재참여 시 joinedAt이 바뀌므로 이전 참여 기간의 메시지를 조회하지 않습니다.
- 읽은 위치의 메시지는 해당 방에 있어야 합니다. 없으면 404 `CHAT_MESSAGE_NOT_FOUND`이며, 이미 기록한 위치보다 앞선 요청은 무시합니다. 반복 기록은 204입니다.
- 미읽음 개수는 현재 입장 이후·읽은 위치 이후·마지막 메시지 ID 이하의 다른 회원 메시지를 셉니다. 본인 전송은 제외하며 비어 있는 방의 lastMessageId는 0입니다.

### 권한과 실패

- 공용 인증 인터셉터는 토큰 만료·회원 탈퇴·인증 버전을 확인합니다. 구독은 `/user/queue/events`만 허용하고 SEND는 모두 거부합니다.
- 토큰 만료·계정 무효화는 서버가 연결을 종료합니다. 방을 나가면 그 방의 이벤트를 더 보내지 않고 본인에게 `ROOM_LEFT`를 보내며 연결은 유지합니다. 재연결 시 유효한 토큰으로 다시 인증합니다.
- 계정 확인 저장소 장애는 토큰 무효화와 구분합니다. 메시지 전송 실패는 HTTP 오류로 응답하며 실시간 연결에 영향을 주지 않습니다.
- 수정·삭제·첨부 파일은 현재 제공하지 않습니다.

## 검증

`ChatMessageServiceTest`, `ChatMessageControllerTest`, `ChatMessageTest`, STOMP 인증·만료·연결 종료·저장소 장애 테스트가 메시지 저장·구독·조회·읽은 위치·미읽음과 권한을 확인합니다.

## 관련 문서

- [방 참여 상태](../room/README.md)
- [ChatMessageService](../../../src/main/java/com/daebangg/sayroam/chat/application/service/ChatMessageService.java)
- [실시간 연결·STOMP 계약](../../infrastructure/websocket.md)
- [STOMP 인증](../../../src/main/java/com/daebangg/sayroam/global/websocket/StompAuthInterceptor.java)
- [도메인 목록](../README.md)
