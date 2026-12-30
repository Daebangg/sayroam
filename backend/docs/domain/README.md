# 도메인 문서

현재 구현된 도메인을 소스 패키지의 책임에 따라 분류합니다. 공개 API가 있는 도메인과 모델만 있는 도메인을 구분합니다. 각 도메인 문서는 `라우터 → 정책 → 검증 → 관련 문서` 순서로 읽습니다.

| 도메인 | 책임 | 문서 |
| --- | --- | --- |
| `auth` | 가입·인증·토큰·본인 확인·비밀번호·탈퇴 흐름 | [인증 라우터와 정책](auth/README.md) |
| `user` | 회원 생성·계정 상태 변경·프로필·공개 이미지·로그인 수단 조회 | [회원 라우터와 정책](user/README.md) |
| `companion` | 모집·후보 탐색·매칭 요청·확정·요청 알림 | [동행 라우터와 정책](companion/README.md) |
| `recruitment` | 모집글·멤버·1:1 문의·참여 신청 | [모집 채팅과 참여 신청](recruitment/README.md) |
| `notification` | 본인 알림 조회·읽음 상태·숨김·생성 기준 | [알림 라우터와 정책](notification/README.md) |
| `trip` | 여행·초대·참여·장소 관리 | [여행 라우터와 정책](trip/README.md) |
| `room` | 방 유형·참여·나가기·멤버 | [방 라우터와 정책](room/README.md) |
| `chat` | REST·STOMP·메시지·읽은 위치 | [채팅 라우터와 정책](chat/README.md) |
| `destination` | 선택 목록·이름 검색·활성 여부 | [여행지 라우터와 정책](destination/README.md) |
| `place` | TourAPI 검색·음식점·카페 검색·장소 저장·직접 추가 | [장소 라우터와 정책](place/README.md) |
| `travelstyle` | 프로필 질문·네 문항 응답 | [여행 스타일 라우터와 정책](travelstyle/README.md) |
| `settlement` | 지출·분담 모델만 구현, API 미구현 | [정산 라우터와 정책](settlement/README.md) |

계정 삭제가 회원 데이터를 정리하더라도 진입점과 본인 확인 흐름의 소유자인 `auth`에 문서를 둡니다.
모집에 저장하는 여행 스타일은 프로필의 여행 스타일과 수명주기가 다르므로 `companion`에서 설명합니다.

`common`의 값 객체와 `global` 기반 설정은 별도 업무 API 도메인으로 분류하지 않습니다.

- [문서 목록과 작성 형식](../README.md)
- [공통 아키텍처 규약](../architecture/README.md)
