# 모집 채팅과 참여 신청 (`recruitment`)

모집글·1:1 채팅·참여 신청 API와 모집 이벤트 처리는 기본으로 활성화됩니다. 환경별로 비활성화하려면 `APP_RECRUITMENT_ENABLED=false`를 지정합니다.

## 라우터

### 1:1 채팅

| 메서드 | 경로 | 인증·검증 | 역할 |
| --- | --- | --- | --- |
| `POST` | `/api/recruitments/{recruitmentId}/chat` | Bearer·문의자 | 대화방 개설 또는 기존 방 반환 |
| `GET` | `/api/recruitment-chats/{roomId}` | Bearer·방에 참여 중인 당사자 | 모집글 요약과 문의자의 참여·신청 상태 조회 |
| `DELETE` | `/api/recruitment-chats/{roomId}/guest` | Bearer·방에 참여 중인 방장 | 대화에서 문의자 내보내기 |

### 참여 신청

| 메서드 | 경로 | 인증·검증 | 역할 |
| --- | --- | --- | --- |
| `POST` | `/api/recruitments/{recruitmentId}/applications` | Bearer·문의자 | 채팅방에서 신청 또는 `fromPost=true`로 직접 신청 |
| `DELETE` | `/api/recruitment-applications/{applicationId}` | Bearer·신청자 | 대기 신청 철회 |
| `PATCH` | `/api/recruitment-applications/{applicationId}` | Bearer·방장 | `status`에 `ACCEPTED` 또는 `REJECTED` 전달 |
| `GET` | `/api/recruitment-applications/{applicationId}` | Bearer·방장 또는 신청자 | 신청 상세 조회 |
| `GET` | `/api/recruitments/{recruitmentId}/applications` | Bearer·방장 | 모집글별 받은 신청 이력 |
| `GET` | `/api/recruitment-applications/me` | Bearer·본인 | 보낸 신청 이력 |

### 채팅 화면에서 모집글 ID 확인

- 모집글에서 방을 열면 `POST /api/recruitments/{recruitmentId}/chat` 응답에 `roomId`와 `recruitment.recruitmentId`가 함께 옵니다.
- `GET /api/rooms` 목록에서 진입한 경우 `roomId`로 `GET /api/recruitment-chats/{roomId}`를 조회합니다. 목록의 `COMPANION` 유형은 기존 동행 방도 사용합니다. 모집 정보가 없으면 신청 버튼을 표시하지 않습니다.
- 참여 신청에는 `recruitment.recruitmentId`를 사용하고, 수락·거절·철회에는 `application.applicationId`를 사용합니다.

## 정책

### 모집글과 여행 스타일

- `GET /api/recruitments`와 `GET /api/recruitments/{recruitmentId}`는 공개 목록과 상세입니다. 회원은 `/api/recruitments/recommendations`에서 추천을 조회합니다. 후보를 주기적으로 탐색하거나 발견 알림을 보내지 않습니다.
- 모집글 작성 시 여행 스타일을 생략하면 [프로필 응답](../travelstyle/README.md)을 복사합니다. 저장한 네 문항 점수는 이후 프로필 변경과 독립적으로 유지합니다.
- 이전 동행 요청과 모집글의 참여 신청은 별개의 기록입니다. 기존 채팅방은 유지하고, 이전 요청 ID를 새 신청이나 모집글 ID로 사용하지 않습니다.

### 공개 프로필

- 모집자·신청자·채팅 상대·멤버 프로필은 등록된 성별(`gender`)과 연령대(`ageDecade`)를 표시합니다. 미등록 항목만 `null`입니다. 비회원도 모집글에서 모집자 프로필을 봅니다.
- 한국 날짜 기준 만 나이가 27세이면 `ageDecade`는 20입니다. 생년월일과 정확한 나이는 동행 응답에 포함하지 않으며 참여 조건은 실제 만 나이와 성별로 판정합니다.
- 방장에게는 `/members`에서 관리용 명단과 방 ID를, 참여 중인 멤버에게는 `/member-profiles`에서 방장과 멤버의 공개 프로필만 제공합니다.

### 채팅

- 새 문의와 자진 퇴장 후 재입장 시 모집 상태와 나이·성별 조건을 검사합니다. 조건 불일치와 자기 글 문의는 403, 정원 도달·여행 확정·기간 만료는 409입니다. 이미 참여 중인 대화는 모집이 끝나도 열 수 있습니다.
- 모집글을 잠근 뒤 문의자별로 방을 하나만 연결합니다. 최초 개설 시 방장과 문의자가 참여합니다. 채팅하기로 개설할 때만 방장에게 개설 알림을 한 번 저장합니다.
- `viewerIsHost`는 조회자가 방장인지 나타냅니다. `participation`과 `application`은 모두 문의자 기준입니다. 신청 이력이 없으면 `application`은 null입니다. 미처리 신청은 여행 확정 시 `CLOSED`, 기간 만료 시 `EXPIRED`로 표시합니다. 조회 시 신청 원본은 변경하지 않습니다.
- 방을 나가려면 `DELETE /api/rooms/{roomId}/members/me`를 사용합니다. 문의자가 자진 퇴장하면 같은 방에 다시 참여할 수 있습니다. 대화에서 내보낸 문의자는 재입장할 수 없습니다. 모집 멤버 자격은 두 경우 모두 유지합니다.

### 참여 신청

- 모집글에서 직접 신청하면 `POST /api/recruitments/{recruitmentId}/applications?fromPost=true` 한 번으로 기존 대화를 찾거나 채팅 조건을 확인해 방을 개설·재입장합니다. 방에서 내보낸 회원은 재입장할 수 없습니다. 대화방 처리, 신청과 채팅 메시지 저장, 신청 알림은 하나의 트랜잭션으로 처리하고 개설 알림은 보내지 않습니다.
- 채팅방에서 참여 신청을 누르면 모집글 ID만 전달합니다. 서버는 해당 모집글과 로그인한 문의자의 1:1 채팅방을 찾아 참여 상태를 확인합니다. 방이 없거나 이미 퇴장한 경우 403을 반환하며 방을 개설하거나 재입장시키지 않습니다.
- 모집 중인 글에만 신청할 수 있습니다. 한 방에 대기 중인 신청은 한 건만 허용합니다. 이미 참여 중인 멤버와 모집에서 내보낸 회원은 신청할 수 없습니다.
- 철회한 신청은 `WITHDRAWN`으로 보존합니다. 철회·거절·자진 탈퇴 후 다시 신청하면 별도 ID를 발급합니다. 목록은 최신 신청부터 반환합니다.
- 방장이 수락하면 같은 트랜잭션에서 멤버와 인원수를 갱신합니다. 마지막 자리에 여러 신청을 동시에 수락하면 한 건만 성공합니다. 정원이 찬 동안 다른 대기 신청은 철회하거나 거절할 수 있습니다.
- 신청 시 기존 채팅방에서도, 수락 시에도 신청자의 최신 만 나이와 성별을 확인합니다. 필요한 정보가 없거나 조건이 맞지 않으면 403을 반환합니다. 수락에 실패한 신청은 대기 상태를 유지하며 거절과 철회는 가능합니다. 기존 대화는 계속 이용할 수 있습니다.
- 여행지·기간이나 최소 나이·최대 나이·성별 조건이 바뀌면 기존 참여자는 유지하고 대기 신청만 `CONDITIONS_CHANGED`로 변경합니다. 신청자는 바뀐 글을 확인하고 다시 신청할 수 있습니다. 여행 확정이나 글 삭제 시 남은 대기 신청은 `CLOSED`로 변경합니다. 삭제된 글의 신청은 목록과 상세에서 제외합니다.
- 여행을 확정하지 않고 종료일이 지나면 한국 날짜 기준으로 대기 신청을 `EXPIRED`로 표시하고 철회와 응답을 막습니다. 만료 여부는 조회와 처리 시점에 판단합니다.

## 멤버 변경과 여행 확정 알림

- 멤버가 참여를 취소하면 방장에게, 방장이 멤버를 내보내면 해당 멤버에게 모집글 ID를 담아 알립니다. 모집 채팅방에서만 나가거나 내보낸 경우에는 이 알림을 보내지 않습니다.
- 여행 확정 시 현재 참여 중인 멤버에게 생성된 여행 ID를 담아 알립니다. 방장, 미처리 신청자, 이미 떠난 멤버는 수신 대상에서 제외합니다. [알림 유형과 이동 대상](../notification/README.md#모집-멤버-변경과-여행-확정)을 참고합니다.

## 검증

`./backend/gradlew -p backend test --tests '*RecruitmentChatServiceTest'`로 개설·알림·접근 권한·재입장·내보내기·신청 상태 조회를 확인합니다.

`./backend/gradlew -p backend test --tests '*RecruitmentApplicationServiceTest'`로 신청·응답·철회·재신청, 권한, 알림, 여행 변경과 확정에 따른 처리, 마지막 자리의 동시 수락을 검증합니다.

`./backend/gradlew -p backend test --tests '*RecruitmentNotificationTest'`로 멤버 변경과 여행 확정 알림의 수신자·이동 대상, 재참여 후 탈퇴, 중복 이벤트 처리를 검증합니다.

## 관련 문서

- [도메인 목록](../README.md)
- [방 참여와 퇴장](../room/README.md)
- [메시지](../chat/README.md)
- [알림](../notification/README.md)
