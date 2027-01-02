# 여행 스타일 (`travelstyle`)

활성 질문과 본인의 프로필 여행 스타일 응답을 관리합니다. 모집에 복사한 스타일은 Recruitment가 별도로 보관합니다.

## 라우터

| 메서드 | 경로 | 인증·검증 | 역할 |
| --- | --- | --- | --- |
| `GET` | `/api/users/me/travel-style` | Bearer | 활성 질문·본인 응답 조회 |
| `PATCH` | `/api/users/me/travel-style` | Bearer | 네 문항 응답 전체 저장 |

## 정책

- 질문은 sortOrder·ID 순이며 미응답 점수는 null입니다. 비활성 질문은 반환하지 않습니다.
- PATCH는 `answers` 배열로 `planning`, `daily-pace`, `time-together`, `spending` 네 코드를 한 번씩 받습니다.
- 각 항목은 `{code, score}`이며 score는 1~5의 정수입니다. 중복·알 수 없는 코드·부분 응답·null·문자열 점수·추가 필드는 거절합니다.
- `UserTravelStyle`이 점수 범위를 검증합니다. 회원·질문 조합은 DB에서 유일하며 기존 응답은 점수를 변경하고 최초 응답은 생성합니다.
- 저장 시 회원을 잠그고 활성 상태·인증 버전을 다시 확인합니다. 탈퇴·인증 무효화와 경쟁한 요청은 잘못된 응답을 남기지 않도록 처리합니다.
- 프로필을 변경해도 기존 모집의 저장 스타일을 바꾸지 않습니다. 모집 생성에서 스타일을 생략한 경우에만 초기값으로 복사합니다.
- 회원 확인은 `UserService.ensureCurrentUser`, 저장 전 회원 잠금은 `UserService.lockCurrentUser`에 위임합니다. TravelStyleService는 UserRepository나 User 엔티티를 직접 참조하지 않습니다.
- 회원 탈퇴 시 `TravelStyleService.deleteForUser`가 기존 트랜잭션에 `MANDATORY`로 참여해 개인 응답을 삭제합니다. 공용 질문은 삭제하지 않습니다.

## 검증

인증·프로필 통합 테스트에서 질문 조회·전체 저장·코드·점수 오류와 동시 변경을 확인하고, Recruitment 테스트에서 모집 스타일의 독립성을 확인합니다.

## 관련 문서

- [모집별 스타일](../recruitment/README.md#모집글과-여행-스타일)
- [회원](../user/README.md)
- [TravelStyleService](../../../src/main/java/com/daebangg/sayroam/travelstyle/application/service/TravelStyleService.java)
- [도메인 목록](../README.md)
