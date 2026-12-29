# 여행 (`trip`)

여행 생성·이름 변경·초대·참여와 여행에 담은 장소를 관리합니다. 여행의 접근 권한은 연결된 채팅방의 참여 상태를 기준으로 판단합니다.

## 라우터

| 메서드 | 경로 | 인증·검증 | 역할 |
| --- | --- | --- | --- |
| `POST` | `/api/trips` | Bearer | 여행·TRIP 채팅방 생성, 생성자 참여 |
| `PATCH` | `/api/trips/{tripId}` | Bearer·참여 중 | 여행 이름 변경 |
| `GET` | `/api/trips` | Bearer | 볼 수 있는 여행 목록 |
| `GET` | `/api/trips/{tripId}` | Bearer·참여 중 | 여행 상세 |
| `POST` | `/api/trips/{tripId}/invitation` | Bearer·참여 중 | 초대 코드 발급·유효 코드 재사용 |
| `GET` | `/api/trips/{tripId}/invitation` | Bearer·참여 중 | 현재 유효한 초대 코드 조회 |
| `POST` | `/api/trip-members` | Bearer·유효 초대 코드 | 여행 채팅방 참여·재참여 |
| `POST` | `/api/trips/{tripId}/places` | Bearer·참여 중 | 검색한 장소·가게 추가 |
| `POST` | `/api/trips/{tripId}/custom-places` | Bearer·참여 중 | 직접 입력한 장소 추가 |
| `GET` | `/api/trips/{tripId}/places` | Bearer·참여 중 | 담은 장소 목록 |
| `PATCH` | `/api/trip-places/{tripPlaceId}/position` | Bearer·참여 중 | 담은 장소의 일차·순서 변경 |
| `DELETE` | `/api/trip-places/{tripPlaceId}` | Bearer·참여 중 | 담은 장소 한 건 삭제 |

## 정책

### 생성과 접근 권한

- 활성 Destination과 시작일이 종료일 이하인 여행 기간을 사용합니다. 여행·방 생성·생성자 참여는 같은 트랜잭션에서 처리합니다.
- 연결된 방에서 JOINED인 회원이 조회·이름 변경·초대·장소 추가·이동·삭제를 할 수 있습니다. 생성자도 방에서 나가면 접근할 수 없습니다.
- 접근할 수 없는 여행은 없는 여행과 같이 404 `TRIP_NOT_FOUND`입니다. 목록은 최신 생성순이며 지난 여행도 포함합니다.

### 이름과 초대

- 이름은 앞뒤 공백 제거 후 최대 30 코드 포인트입니다. 생성 시 null·빈 값은 이름 없음, 수정 시 null은 유지·빈 문자열은 삭제입니다.
- 여행당 초대 코드 하나를 관리합니다. 32바이트 난수를 Base64URL로 인코딩하며 발급 시각부터 7일간 유효합니다. 만료 시각과 같은 시각까지 허용합니다.
- 아직 유효하면 발급 요청에도 같은 코드를 반환하고, 만료되면 새 코드로 교체합니다. 조회할 유효 코드가 없으면 응답의 코드는 null입니다.
- `POST /api/trip-members`의 본문으로 `invitationCode`를 받습니다. 유효한 코드로 이미 참여 중인 회원이 다시 요청해도 중복 멤버를 만들지 않습니다. 잘못되거나 만료된 코드는 404입니다.

### 장소

- 검색한 장소는 출처 `source`, `sourceId`, 일차 `day`, 메모 `memo`로 추가합니다. `source`는 TourAPI 장소면 `TOUR`, 음식점·카페면 `STORE`이고 생략하면 `TOUR`입니다. 장소 이름·분류·주소·좌표는 서버가 조회하며, 이미 저장된 장소는 재사용합니다.
- 직접 추가는 이름·위도·경도를 받습니다. 외부 API를 호출하지 않고 CUSTOM 장소를 새로 저장하며 같은 이름·좌표여도 중복 제거하지 않습니다.
- `day`는 1일부터 여행 마지막 날까지이며 null이면 미정입니다. 메모는 선택값으로 현재 구현은 UTF-16 길이 255 이하를 허용합니다.
- 동일 장소를 한 여행에 여러 번 담을 수 있습니다. 목록은 일차순·미정 마지막·같은 일차에서는 정한 순서이며 저장된 정보만 반환합니다.
- 추가할 때는 순서(`visit_order`)를 비워 둡니다. 비어 있는 장소는 순서가 있는 장소들 뒤에 추가한 순서로 놓입니다. 이 정렬은 목록 조회 쿼리와 `Itinerary`에서 같아야 합니다.
- 이동은 일차 `day`와 그 일차에서의 순서 `order`(1부터)를 항상 함께 받습니다. `day`가 null이면 미정으로 옮기며 생략하면 400입니다. `order`가 장소 수보다 크면 마지막에 놓습니다. 도착한 일차의 장소에만 1부터 순서를 다시 매기므로 이동·삭제로 빠진 번호는 비어 있을 수 있습니다.
- 추가·이동·삭제는 여행 행을 먼저 잠가 차례대로 처리합니다. 잠금 순서가 다르면 교착이 생길 수 있어 장소보다 여행을 먼저 잠급니다.
- 삭제는 추가한 회원과 관계없이 여행에 참여 중이면 할 수 있습니다. `trip_place` 행만 지우고 `place`는 남깁니다. 없거나 이미 삭제된 장소, 접근할 수 없는 여행의 장소는 구분하지 않고 404 `TRIP_PLACE_NOT_FOUND`입니다.
- 접근 권한과 일차는 장소 등록 전에 검사합니다. 여행지 선택은 지도 초기 위치와 음식점·카페 검색 순서의 기준이며 장소의 지역을 제한하지 않습니다.

## 검증

`TripControllerTest`, `TripServiceTest`, `TripTest`, `TripPlaceTest`, `ItineraryTest`, `TripInvitationTest`에서 접근 권한·생성 롤백·초대·기간·문자 수·장소 추가·이동·삭제와 목록을 확인합니다.

## 관련 문서

- [방과 참여 상태](../room/README.md)
- [장소 검색·저장](../place/README.md)
- [여행지](../destination/README.md)
- [TripService](../../../src/main/java/com/daebangg/sayroam/trip/application/service/TripService.java)
- [도메인 목록](../README.md)
