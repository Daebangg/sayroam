# 백엔드 문서

기능의 HTTP 진입점과 업무 규칙은 [도메인 문서](domain/README.md), 공통 설계 기준은
[아키텍처 규약](architecture/README.md)에서 확인합니다.
앱 실행·개인 설정은 [백엔드 README](../README.md), DB 변경은 [마이그레이션 안내](../gradle/README.md)를 따릅니다.

## 도메인

| 도메인 | 라우터·정책 | 세부 문서 |
| --- | --- | --- |
| 인증 (`auth`) | [인증](domain/auth/README.md) | 가입·이메일 인증·로그인·갱신·로그아웃·소셜 인증·계정 관리 |
| 회원 (`user`) | [회원](domain/user/README.md) | 회원 생성·계정 상태 변경·본인 정보·프로필 사진·로그인 수단 |
| 동행 (`companion`) | [동행](domain/companion/README.md) | 모집·후보 조회·요청·수락·백그라운드 탐색·모집별 스타일 |
| 알림 (`notification`) | [알림](domain/notification/README.md) | 목록·개수·읽음 상태·삭제·생성 정책 |
| 여행 (`trip`) | [여행](domain/trip/README.md) | 여행·초대·참여·장소 관리 |
| 방 (`room`) | [방](domain/room/README.md) | 방 유형·참여·나가기·멤버 |
| 채팅 (`chat`) | [채팅](domain/chat/README.md) | REST·STOMP·메시지·읽은 위치 |
| 여행지 (`destination`) | [여행지](domain/destination/README.md) | 선택 목록·이름 검색·활성 여부 |
| 장소 (`place`) | [장소](domain/place/README.md) | TourAPI 검색·음식점·카페 검색·장소 저장·직접 추가 |
| 여행 스타일 (`travelstyle`) | [여행 스타일](domain/travelstyle/README.md) | 프로필 질문·네 문항 응답 |
| 정산 (`settlement`) | [정산](domain/settlement/README.md) | 지출·분담 모델만 구현, API 미구현 |

## 아키텍처

- [아키텍처·코드 작성 규칙](architecture/README.md): 계층·변수명·DTO 검증·캡슐화·Query·타 도메인 접근 기준

## 인프라

- [로그 구성과 요청 추적](infrastructure/logging.md)
- [공통 이메일 템플릿](infrastructure/email-templates.md)
- [실시간 연결·STOMP 계약](infrastructure/websocket.md)

## 개발 환경

- [실행·설정·빌드·계약 관리](development/README.md)

## 도메인 문서 작성 형식

문서는 `domain/<소스 패키지 이름>/`에 둡니다. 도메인의 `README.md`는 라우터·정책 색인이며,
세부 기능이 있는 경우 같은 디렉터리의 기능 문서로 연결합니다. 한 문서로 충분한 도메인은 README에서 설명합니다.

| 순서 | 항목 | 작성 기준 |
| --- | --- | --- |
| 1 | `라우터` | `메서드 / 경로 / 인증·검증 / 역할` 표. 요청·응답 예시와 브라우저 전달 방법은 하위 항목에 둡니다. |
| 2 | `정책` | 접근 권한·입력·상태 전환·중복·만료·실패·재시도·트랜잭션 기준을 주제별로 설명합니다. |
| 3 | `검증` | 실행 방법·자동 검사 범위·실제 확인과 미확인 범위를 구분합니다. 과거 검증 기록은 이번 변경의 실행 결과로 표현하지 않습니다. |
| 4 | `관련 문서` | 상위 도메인 색인·공통 규약·함께 사용하는 기능을 상대 링크로 연결합니다. |

라우터의 메서드·경로는 Controller, 계약은 Api·Request·Response와 실행 서버의 OpenAPI를 기준으로 확인합니다.
정책은 엔티티·값 객체·서비스와 기존 검증을 근거로 작성하며, 미구현·후속 범위를 구현된 동작과 구분합니다.
같은 정책의 상세는 해당 기능 문서에서 관리하고 도메인 색인에서는 요약과 링크를 제공합니다.
아키텍처·개발 환경·인프라 문서는 목적에 맞는 구성을 유지하며 도메인 형식을 강제하지 않습니다.
