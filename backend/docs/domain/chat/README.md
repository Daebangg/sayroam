# 채팅 (`chat`)

방 참여 회원의 메시지 저장·실시간 전달·이력 조회와 읽은 위치·미읽음 개수를 제공합니다.

## 라우터

| 메서드 | 경로 | 인증·검증 | 역할 |
| --- | --- | --- | --- |
| `GET` | `/api/rooms/{roomId}/messages` | Bearer·JOINED | 마지막 수신 ID 이후 메시지 조회 |
| `PATCH` | `/api/rooms/{roomId}/read-position` | Bearer·JOINED | 마지막으로 읽은 메시지 ID 기록 |
| `GET` | `/api/rooms/{roomId}/messages/summary` | Bearer·JOINED | 미읽음 개수·마지막 메시지 ID 조회 |

### WebSocket·STOMP

| 종류 | 경로·목적지 | 인증·검증 | 역할 |
| --- | --- | --- | --- |
| WebSocket | `/ws` | STOMP CONNECT에서 인증 | 연결 진입점 |
| CONNECT | `Authorization: Bearer <accessToken>` | 토큰·활성 회원·인증 버전 | 연결 주체 확정 |
| SEND | `/app/rooms/{roomId}/messages` | 활성 회원·JOINED | `{clientMessageId, content}` 메시지 저장 |
| SUBSCRIBE | `/topic/rooms/{roomId}` | 활성 회원·JOINED | 커밋된 방 메시지 수신 |
| SUBSCRIBE | `/topic/rooms/{roomId}/members` | 활성 회원·JOINED | 멤버 변화 수신 |
| SUBSCRIBE | `/user/queue/messages` | 인증된 본인 연결 | 본인 전송 결과 수신 |
| SUBSCRIBE | `/user/queue/errors` | 인증된 본인 연결 | 전송 오류 수신 |
| SUBSCRIBE | `/user/queue/rooms` | 인증된 본인 연결 | 방 멤버십 알림 수신 |

로그인한 동안 탭마다 웹소켓 연결 하나를 공유합니다. 개인 큐는 연결 직후 구독하고, 방 화면에서는 그 방의 메시지·멤버 채널만 추가 구독합니다. 방 화면을 떠나면 해당 방 구독을 해제하고 공용 연결은 유지합니다.

## 정책

### 메시지와 중복

- 발신자는 CONNECT의 인증 주체이며 요청값으로 바꾸지 않습니다. 전송 전에 활성 계정·인증 버전·방 참여 여부를 확인합니다.
- TEXT 메시지는 빈 내용·공백만 있는 내용을 거절하고 최대 500 코드 포인트를 허용합니다. clientMessageId는 UUID 형식입니다.
- 발신자·clientMessageId는 DB에서 유일합니다. 이미 저장된 같은 조합을 찾으면 재저장하지 않고 기존 메시지를 반환합니다. 클라이언트는 메시지별 ID를 발급하고 재전송에는 같은 ID를 사용합니다.
- 메시지 저장 트랜잭션이 커밋된 후 방 채널에 전달합니다. 브로커 수신만으로 이력을 대신하지 않고 재연결 후 REST로 누락 구간을 조회합니다.

### 조회와 읽은 위치

- `afterId`는 기본 0, `size`는 기본 100·범위 1~100입니다. ID 오름차순이며 현재 joinedAt 이후의 메시지만 반환합니다.
- 재참여 시 joinedAt이 바뀌므로 이전 참여 기간의 메시지를 조회하지 않습니다.
- 읽은 위치의 메시지는 해당 방에 있어야 합니다. 없으면 404 `CHAT_MESSAGE_NOT_FOUND`이며, 이미 기록한 위치보다 앞선 요청은 무시합니다. 반복 기록은 204입니다.
- 미읽음 개수는 현재 입장 이후·읽은 위치 이후·마지막 메시지 ID 이하의 다른 회원 메시지를 셉니다. 본인 전송은 제외하며 비어 있는 방의 lastMessageId는 0입니다.

### 권한과 실패

- 공용 인증 인터셉터는 토큰 만료·회원 탈퇴·인증 버전을 확인합니다. `/user/queue/` 개인 큐와 도메인이 허용한 방 채널을 구독할 수 있고, SEND는 `/app/` 아래 등록된 핸들러가 처리합니다.
- 토큰 만료·계정 무효화는 서버가 연결을 종료합니다. 방 나가기는 LEFT 알림으로 해당 방 구독만 해제하며, 5초 뒤에도 구독이 남은 연결만 서버가 종료합니다. 재연결 시 유효한 토큰으로 다시 인증합니다.
- 계정 확인 저장소 장애는 토큰 무효화와 구분합니다. 전송 중 인증 저장소 장애는 연결을 유지하며 오류 큐로 전달하고, 무효화된 인증은 연결을 종료합니다.
- 수정·삭제·첨부 파일·메시지 전송용 REST POST는 현재 제공하지 않습니다.

## 검증

`ChatMessageServiceTest`, `ChatMessageControllerTest`, `ChatMessageTest`, STOMP 인증·만료·연결 종료·저장소 장애 테스트가 메시지 저장·구독·조회·읽은 위치·미읽음과 권한을 확인합니다.

## 관련 문서

- [방 참여 상태](../room/README.md)
- [ChatMessageService](../../../src/main/java/com/daebangg/sayroam/chat/application/service/ChatMessageService.java)
- [실시간 연결·STOMP 계약](../../infrastructure/websocket.md)
- [STOMP 인증](../../../src/main/java/com/daebangg/sayroam/global/websocket/StompAuthInterceptor.java)
- [도메인 목록](../README.md)
