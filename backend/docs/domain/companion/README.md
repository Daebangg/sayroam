# 동행 (`companion`)

동행 모집과 후보 조회, 요청·수락·동행 확정을 담당합니다.
채팅방 생성·참여는 RoomService, 알림 생성은 NotificationService에 연결합니다.

## 라우터

모든 라우터는 Bearer 인증을 사용합니다. 사용자 ID는 요청값으로 받지 않고 인증 주체에서 가져옵니다.

| 메서드 | 경로 | 인증·검증 | 역할 |
| --- | --- | --- | --- |
| `POST` | `/api/companion-searches` | Bearer | 모집글 등록 |
| `PUT` | `/api/companion-searches/{searchId}` | Bearer·본인 모집 | 모집 조건 교체·버전 갱신 |
| `PATCH` | `/api/companion-searches/{searchId}` | Bearer·본인 모집 | 일반 종료·재개 |
| `DELETE` | `/api/companion-searches/{searchId}` | Bearer·본인 모집 | 마감·만료된 모집글 삭제 |
| `GET` | `/api/companion-searches/me` | Bearer | 본인 모집 목록 |
| `GET` | `/api/companion-searches/{searchId}/matching-status` | Bearer·본인 모집 | 현재 모집 조건 버전과 후보 조회 가능 여부 |
| `GET` | `/api/companion-searches/{searchId}/candidates` | Bearer·본인 모집 | 저장된 조건으로 후보 조회 |
| `GET` | `/api/companion-candidates` | Bearer | 등록 전 조건으로 후보 미리보기 |
| `POST` | `/api/companion-searches/{searchId}/requests` | Bearer·본인 모집 | [요청 생성·기존 요청 반환](requests.md) |
| `GET` | `/api/companion-searches/{searchId}/requests` | Bearer·본인 모집 | [보낸·받은 요청 목록](requests.md) |
| `GET` | `/api/companion-requests/{requestId}` | Bearer·요청 당사자 | [요청 상세](requests.md) |
| `PATCH` | `/api/companion-requests/{requestId}` | Bearer·수신자 | [요청 수락·거절](requests.md) |
| `POST` | `/api/companion-requests/{requestId}/cancel` | Bearer·요청 당사자 | [동행 확정 취소](requests.md) |

모집 등록·수정·재개 시 별도 탐색 작업을 만들지 않습니다. 기존 화면은 `matching-status`에서
모집 조건 버전(`matchingRevision`)을 확인한 뒤 후보 목록을 직접 조회합니다.
조회 가능한 모집은 `NOT_REQUESTED`, 마감·만료·확정 또는 여행지 ID가 없는 모집은 `SKIPPED`입니다.
기존 후보 발견 알림과 채팅 이력은 보존하며 새 후보 발견 알림은 발송하지 않습니다.

## 정책

| 주제 | 기준 | 상세 |
| --- | --- | --- |
| 모집 입력 | 활성 여행지·올바른 기간·완성된 스타일을 사용합니다. 제목 최대 80자·소개글 최대 200자는 코드 포인트로 셉니다. | [모집·요청 규칙](requests.md), [모집별 스타일](travel-style.md) |
| 모집 한도 | 회원당 기간이 남은 ACTIVE 모집은 종료일 당일을 포함해 최대 3개입니다. CLOSED는 재개할 수 있고 CONFIRMED는 직접 종료·재개·수정할 수 없습니다. | [모집별 스타일](travel-style.md), [확정 정책](requests.md) |
| 후보 조건 | 같은 여행지·겹치는 기간·상호 나이·성별 조건을 적용합니다. 내 모집이 만료되면 후보를 조회할 수 없고, 겹치는 기간이 지난 상대는 후보 목록과 미리보기에서 제외합니다. | [요청 가능 조건](requests.md) |
| 조회 조건 | 제목 검색과 페이지·정렬은 Query DTO로 전달합니다. 기본 0페이지·20건·OVERLAP이며 페이지당 최대 100건입니다. | [조회·서비스 경계](requests.md) |
| 프로필·스타일 | 공개 나이·성별은 모집별 설정을 따릅니다. 스타일은 프로필과 분리된 모집 저장값으로 비교합니다. | [모집별 스타일](travel-style.md) |
| 요청·확정 | 모집 쌍의 요청은 하나이며 수신자만 응답합니다. 수락 시 양쪽 모집 확정·2인 채팅·다른 대기 요청 만료·알림을 같은 트랜잭션에서 처리합니다. | [요청·수락](requests.md) |
| 만료·반복 요청 | 조회는 표시 상태만 계산합니다. 변경 작업에서 만료를 저장하며, 저장된 만료나 같은 결정의 반복 처리로 새 방·요청을 만들지 않습니다. | [만료·멱등 처리](requests.md) |
| 동시 처리 | 회원 ID → 모집 ID 순서로 잠그고 최신 조건을 재검증합니다. | [트랜잭션](requests.md) |

## 검증

`CompanionSearchApiIntegrationTest`, `CompanionSearchLimitIntegrationTest`, `CompanionCandidateApiIntegrationTest`,
`CompanionRequestIntegrationTest`, 매칭·도메인 테스트가 모집 한도·후보 조건·요청 방향·수락·채팅 연결·만료·동시 처리를 확인합니다.
세부 검사와 배포 전제는 각 기능 문서의 `검증` 항목을 따릅니다.

## 관련 문서

- [요청·수락·도메인 책임](requests.md)
- [모집별 여행 스타일](travel-style.md)
- [알림 라우터와 정책](../notification/README.md)
- [도메인 문서 목록](../README.md)
- [CompanionController](../../../src/main/java/com/daebangg/sayroam/companion/presentation/controller/CompanionController.java)
