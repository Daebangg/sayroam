# 실시간 연결(STOMP)

서버가 채팅 메시지와 방 멤버 변화를 클라이언트에게 알리는 STOMP over WebSocket 계약입니다. 웹소켓은 **수신 전용**입니다. 메시지 전송 같은 쓰기는 HTTP API(`POST /api/rooms/{roomId}/messages`)로 합니다.

클라이언트는 로그인한 동안 탭(앱 인스턴스)마다 연결 하나를 유지하고, 그 연결에서 개인 이벤트 큐 하나만 구독합니다. 한 회원은 탭·기기 수만큼 연결을 가질 수 있고, 서버는 같은 회원의 모든 연결로 이벤트를 보냅니다.

## 연결

`/ws`로 WebSocket을 연 뒤 CONNECT 프레임의 `Authorization: Bearer <Access Token>` 헤더로 인증합니다. 토큰이 없거나 잘못됐거나, 계정이 비활성·인증 버전 불일치이면 `UNAUTHENTICATED` ERROR 프레임을 받고 연결이 닫힙니다.

연결은 토큰 만료 시각에 서버가 끊습니다. 클라이언트는 만료 전에 토큰을 갱신해 다시 연결합니다.

서버는 CONNECTED 프레임의 `heart-beat`로 `10000,10000`(10초 간격)을 제안합니다. 클라이언트도 CONNECT에 `heart-beat: 10000,10000`을 보내면 양쪽이 10초마다 heartbeat를 주고받습니다. 정해진 시간 안에 상대에게서 아무것도 오지 않으면 연결이 죽은 것으로 보고 닫으며, 클라이언트는 다시 연결합니다. 절전·네트워크 전환처럼 종료 신호 없이 끊긴 연결을 이것으로 알아챕니다.

## 구독

| 목적지 | 명령 | 언제 |
| --- | --- | --- |
| `/user/queue/events` | SUBSCRIBE (`receipt` 헤더 포함) | 연결 직후 한 번 |

- 구독할 수 있는 목적지는 `/user/queue/events` 하나입니다. 그 밖의 SUBSCRIBE와 모든 SEND는 `ACCESS_DENIED` ERROR 프레임을 받고 연결이 닫힙니다.
- 구독은 `receipt` 헤더와 함께 보내고, **RECEIPT를 받은 뒤** 지금 화면의 상태(방 목록, 열린 방의 메시지·명단)를 REST로 조회합니다. 그래야 구독 직전에 일어난 변화를 놓치지 않습니다. 재연결할 때도 같은 순서로 다시 구독하고 조회합니다.
- 서버는 이벤트를 저장하지 않습니다. 연결이 끊긴 동안의 이벤트는 다시 오지 않으므로 재연결 후 REST 조회로 채웁니다.
- 방 화면에 들어가고 나갈 때는 구독을 바꾸지 않습니다. 받은 이벤트를 `payload.roomId`로 해당 화면에 전달합니다.

## 이벤트 형식

모든 이벤트는 같은 형태로 옵니다. 모르는 `type`은 무시합니다.

```json
{"type": "<EventType>", "payload": { ... }}
```

| type | 받는 회원 | 언제 | payload | 클라이언트 처리 |
| --- | --- | --- | --- | --- |
| `MESSAGE_CREATED` | 그 방에 참여 중인 회원 전원(보낸 회원 포함) | 메시지 저장 후 | 메시지 (아래) | 열린 방이면 추가합니다. 닫힌 방이면 목록의 마지막 메시지·안 읽은 개수만 갱신합니다. |
| `MEMBER_CHANGED` | 그 방에 참여 중인 회원 전원 | 참여·나가기 후, 프로필 변경·탈퇴 후(그 회원이 거쳐 간 방 모두) | `{"roomId": 7}` | 열린 방이면 명단을 REST로 다시 조회합니다. |
| `ROOM_LEFT` | 나간 회원 본인 | 방 나가기 후 | `{"roomId": 7}` | 그 방 화면을 닫고 목록에서 뺍니다. 이미 닫힌 방이면 무시합니다. |

받는 회원은 이벤트를 보내는 시점의 참여 중인 회원으로 정합니다. 방을 나간 회원은 그 뒤의 방 이벤트를 받지 않습니다. `ROOM_LEFT`는 다른 탭·기기 화면을 빨리 정리하기 위한 알림이며, 받지 못했더라도 그 방의 REST 조회가 `ROOM_ACCESS_DENIED`로 거부되면 같은 처리를 합니다.

`MESSAGE_CREATED`의 payload는 메시지 조회 API(`GET /api/rooms/{roomId}/messages`)의 항목과 같은 형태입니다. 같은 메시지가 REST와 이벤트로 함께 올 수 있으므로 `messageId`로 중복을 거릅니다. 보낸 회원은 `clientMessageId`로 자기 전송 결과를 확인합니다.

```json
{"type": "MESSAGE_CREATED", "payload": {"messageId": 101, "roomId": 7, "senderId": 1, "clientMessageId": "6f1c2b6e-8a57-4b7a-9d3e-2f4a1c7e9b10", "content": "안녕", "createdAt": "2026-11-07T10:00:00Z"}}
```

회원 탈퇴의 `RoomService.leaveAll`은 방마다 `ROOM_LEFT`를 보내지 않습니다. 같은 탈퇴 트랜잭션에서 User가 발행한 `LoginsInvalidated`에 따라 커밋 후 해당 회원의 모든 연결을 종료합니다.

## 서버가 연결을 끊는 경우

ERROR 프레임의 `message` 헤더에 이유 코드가 담깁니다.

| 코드 | 경우 | 클라이언트 처리 |
| --- | --- | --- |
| `UNAUTHENTICATED` | 토큰 만료, 비밀번호 변경·전체 로그아웃·탈퇴로 로그인 무효화 | 토큰을 갱신해 다시 연결합니다. 갱신이 실패하면 로그아웃합니다. |
| `AUTHENTICATION_UNAVAILABLE` | 연결·구독 중 계정 확인 저장소 장애 | 잠시 뒤 다시 연결합니다. |
| `ACCESS_DENIED` | `/user/queue/events` 밖 구독, SEND | 클라이언트 버그이므로 다시 연결하지 않고 오류를 남깁니다. |

재연결은 일정 지연(백오프)을 두고 시도합니다.

## 운영 전제

내장 브로커, 접속자 명단(`SimpUserRegistry`), 만료 종료 예약과 로그인 무효화에 따른 종료는 모두 서버 메모리에서 동작합니다. 따라서 서버 한 대를 전제로 합니다. 여러 대로 늘릴 때는 서버 간 이벤트 전달과 연결 종료 전달을 함께 설계해야 합니다. 연결이 끊기지 못한 경우에도 Access Token 수명(최대 15분)이 지나면 만료 종료로 끊깁니다.

## 관련 문서

- [채팅 라우터·정책](../domain/chat/README.md)
- [방 참여·나가기](../domain/room/README.md)
- [아키텍처](../architecture/README.md)
- [문서 목록](../README.md)
