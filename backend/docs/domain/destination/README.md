# 여행지 (`destination`)

여행과 동행 모집에서 선택할 국내 여행지와 활성 여부를 관리합니다. 개별 관광 장소는 Place 도메인입니다.

## 라우터

| 메서드 | 경로 | 인증·검증 | 역할 |
| --- | --- | --- | --- |
| `GET` | `/api/destinations` | Bearer | 활성 여행지 목록·이름 검색 |

## 정책

- `q`는 선택값이며 입력 문자열 최대 길이는 80입니다. 검색어의 공백을 제외하고 이름 또는 검색 이름의 일부가 일치하는 항목을 찾습니다.
- 검색어를 생략하면 활성 여행지를 모두 반환합니다. 정렬은 이름·ID 순이며 결과가 없으면 빈 배열입니다.
- 비활성 여행지는 선택 목록에서 제외합니다. 공개 등록·수정·삭제 API는 제공하지 않습니다.
- 여행 생성과 동행 모집·탐색·요청은 `DestinationService.isAvailable`로 이용 가능 여부를 확인합니다. 기능별 오류 응답은 호출 서비스가 결정합니다.
- 선택한 여행지는 여행 지도 초기 위치, 음식점·카페 검색 순서, 매칭 조건에 사용하며 여행에 추가할 장소의 지역을 제한하지 않습니다.

## 검증

`DestinationApiIntegrationTest`와 여행·동행 테스트가 검색·정렬·활성 여부 및 비활성 여행지의 생성·탐색 거절을 확인합니다.

## 관련 문서

- [여행](../trip/README.md)
- [동행](../companion/README.md)
- [DestinationService](../../../src/main/java/com/daebangg/sayroam/destination/application/service/DestinationService.java)
- [도메인 목록](../README.md)
