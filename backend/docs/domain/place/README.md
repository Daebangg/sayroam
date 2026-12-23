# 장소 (`place`)

TourAPI 장소 검색, 음식점·카페 검색과 여행에 담을 장소의 저장·재사용을 담당합니다. 여행별 일차·메모·추가 권한은 Trip이 관리합니다.

## 라우터

| 메서드 | 경로 | 인증·검증 | 역할 |
| --- | --- | --- | --- |
| `GET` | `/api/places` | Bearer | 키워드·분류·페이지로 TourAPI 장소 검색 |
| `GET` | `/api/stores` | Bearer | 이름·지역·업종으로 음식점·카페 검색 |

여행에 장소를 추가하는 API는 [Trip](../trip/README.md)의 `/places`, `/custom-places`를 사용합니다. Place를 직접 생성하는 공개 API는 없습니다.

## 정책

### TourAPI 검색

- `query`는 앞뒤 공백 제거 후 1~100자이며 필수입니다. `category`는 생략하면 전체 분류, `page`는 기본 1·최소 1입니다.
- 검색 요청마다 TourAPI를 호출하며 검색 결과를 DB에 저장하지 않습니다. 한 페이지는 최대 20개이고 지원하지 않는 분류·축제·여행코스·좌표가 없는 항목은 제외합니다.
- hasNext는 외부 응답의 페이지·전체 개수로 계산합니다. 비정상 응답은 빈 목록으로 바꾸지 않고 외부 조회 실패로 처리합니다.
- 외부 조회 실패는 502 `PLACE_SEARCH_FAILED`, 기능 비활성화는 503 `PLACE_SEARCH_DISABLED`입니다. 서비스 키를 로그·공유 설정에 노출하지 않습니다.

### 음식점·카페 검색

- 소상공인시장진흥공단 상가(상권)정보를 `store` 테이블에 넣고 검색합니다. 넣고 교체하는 방법은 [가게 데이터 적재](../../../data/stores/README.md)를 따릅니다. 데이터를 넣지 않으면 검색 결과가 비어 있습니다.
- `query`는 앞뒤 공백 제거 후 1~100자, `destinationId`는 여행의 여행지 ID이며 모두 필수입니다.
- 공백으로 나눈 단어가 모두 들어 있는 가게를 찾습니다. 두 글자씩 나눈 색인을 쓰므로 한 글자 단어는 무시하고, 남는 단어가 없으면 빈 배열을 응답합니다.
- 여행지 영역 안의 가게를 먼저, 밖의 가게를 뒤에 이름순으로 최대 10개 반환합니다. 숙박은 `store`에 있지만 이 검색에서 제외하고 TourAPI로 찾습니다.

### 장소 데이터 모으기

- 관광공사의 전국 장소와 `store`의 가게를 `place`에 미리 넣어 둘 수 있습니다. 넣는 규칙과 방법은 [장소 데이터 적재](../../../data/places/README.md)를 따릅니다. 위의 두 검색은 아직 이 데이터를 쓰지 않습니다.
- `searchable`은 검색에 보여 줄 장소인지 나타내며 기본값은 꺼짐입니다. 회원이 직접 추가한 장소, 출처에서 사라진 장소, 관광공사와 겹치는 가게는 꺼져 있습니다. `place`에서 검색할 때는 반드시 이 값을 확인합니다.

### 저장과 직접 추가

- 가게(STORE) 추가 시 상가업소번호로 이미 저장된 장소를 재사용하고, 없으면 `store`에서 읽어 저장합니다. 없는 번호는 404 `PLACE_NOT_FOUND`입니다. `store`를 교체하거나 가게가 사라져도 저장된 장소는 바뀌지 않습니다.
- TourAPI 장소 추가 시 sourceId로 이미 저장된 TOUR 장소를 재사용합니다. 없으면 외부 상세 정보를 조회해 저장하며 없는 ID는 404 `PLACE_NOT_FOUND`입니다.
- CUSTOM 장소는 이름과 좌표로 매번 새로 생성합니다. 검색 결과에 포함하지 않고 같은 이름·위치로 합치지 않습니다.
- 이름은 앞뒤 공백 제거 후 필수·현재 UTF-16 길이 100 이하입니다. 좌표는 WGS84 위도 -90~90·경도 -180~180 범위이며 두 값 모두 필요합니다.
- 장소 저장과 여행 연결은 호출한 Trip 트랜잭션에 참여합니다. 여행별 일차·메모는 Place에 저장하지 않습니다.

## 검증

`PlaceControllerTest`, `PlaceServiceTest`, `StoreControllerTest`, `StoreServiceTest`, `TourApiPlaceCatalogTest`, `PlaceTest`, `StoreTest`, `PlaceNameTest`와 Trip 테스트가 입력·외부 오류·검색 필터·저장 재사용·직접 추가를 확인합니다.

## 관련 문서

- [여행 장소 관리](../trip/README.md)
- [PlaceService](../../../src/main/java/com/daebangg/sayroam/place/application/service/PlaceService.java)
- [StoreService](../../../src/main/java/com/daebangg/sayroam/place/application/service/StoreService.java)
- [외부 장소 조회 구현](../../../src/main/java/com/daebangg/sayroam/place/infrastructure/client/TourApiPlaceCatalog.java)
- [도메인 목록](../README.md)
